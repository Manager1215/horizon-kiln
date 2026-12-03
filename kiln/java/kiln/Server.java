package kiln;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerConfigurationConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.Connection;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.SavedDataStorage;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Kiln's server side: Horizon's integrated server calls a mod's code where vanilla's server would, with what that
 * code reads (a snapshot of the player and the world), and gets back what it did (effects, for the server to do).
 * The server waits for the answer; Host runs one command at a time, so a call never meets another.
 *
 * <p>Every call is {@code <command> <call> <world folder> <game time> ...}. A player is 13 fields: {@code <uuid>
 * <name> <dimension> <x> <y> <z> <game mode 0-3> <health> <main hand item> <count> <off hand item> <count>
 * <attributes>}, the attributes as {@code <id> <base> <value>} joined by {@code ;}.
 * <ul>
 *   <li>{@code use ... <item> <main|off> <player>}: a player uses Horizon's item of the id a mod registered
 *       ({@code Item.use});
 *   <li>{@code craft ... <dimension> <size> <stack>...}: a crafting grid Horizon's recipes don't make, for the mods'
 *       own crafting recipes (D-255);
 *   <li>{@code join ... <player>}: a player came into a level, joining the game or changing dimension (Fabric's
 *       {@code ServerEntityEvents.ENTITY_LOAD});
 *   <li>{@code respawn ... <alive 0|1> <old player> <new player>}: a player respawned, the old one as they last were
 *       ({@code ServerPlayerEvents.COPY_FROM}, then {@code ENTITY_LOAD} for the new one, then {@code AFTER_RESPAWN});
 *   <li>{@code use_block ... <x> <y> <z> <state> <face> <main|off> <player>}: a player right clicks a mod's block
 *       ({@code useItemOn}, then {@code useWithoutItem} for the main hand when that says to try without the item);
 *   <li>{@code random_tick ... <dimension> <x> <y> <z> <state>}: a mod's block ticks at random ({@code randomTick});
 *   <li>{@code step_on ... <x> <y> <z> <state> <player>}: a player stands on a mod's block ({@code stepOn});
 *   <li>{@code block_tick ... <dimension> <x> <y> <z> <state>}: its scheduled tick ({@code tick});
 *   <li>{@code neighbor ... <dimension> <x> <y> <z> <state> <moved 0|1>}: a neighbour changed ({@code
 *       neighborChanged});
 *   <li>{@code placement ... <dimension> <x> <y> <z> <default state> <face> <hit x> <hit y> <hit z> <clicked x>
 *       <clicked y> <clicked z> <yaw> <pitch> <sneaking 0|1> <item> <replacing 0|1>}: the state it takes where it is
 *       placed ({@code getStateForPlacement}), answered as a {@code placement} effect;
 *   <li>{@code placed ... <x> <y> <z> <state> <item> <count> <player>}: a player placed it ({@code setPlacedBy});
 *   <li>{@code destroy ... <x> <y> <z> <state> <player>}: a player is breaking it ({@code playerWillDestroy});
 *   <li>{@code block_entity_tick ... <dimension> <x> <y> <z> <state> <type> <token> <nbt>}: the server tick of a mod's
 *       block entity of that type ({@code BlockEntityTicker.tick}), whose saved compound the game has as {@code nbt}
 *       (binary NBT in base64, {@link Nbt}) with that token, or empty when it is still the one Kiln last had of it
 *       ({@link BlockEntities#handed});
 *   <li>{@code from_client ... <hex> <player>}: a player's payload for the mods' server receivers ({@link Net});
 *   <li>{@code connect ... <player>} and {@code disconnect ... <player>}: a player's connection is ready, at their first
 *       tick on the server, or closed ({@code ServerPlayConnectionEvents}: INIT then JOIN, or DISCONNECT), in and
 *       before the game's {@code PlayerList.placeNewPlayer} and {@code remove};
 *   <li>{@code server_commands ...}: the mods register their server commands, answered as {@code usage <level> <usage>}
 *       effects ({@link ServerCommands});
 *   <li>{@code server_command ... <level> <line> <player>}: a player's command, without its slash, for one of them, at their
 *       operator level; what it says back is {@code feedback <json>} effects;
 *   <li>{@code bridge ... <hook> <n> <field>... [<player>]}: Horizon's hook with its {@code n} fields, for the game's
 *       methods a mod's mixin goes into ({@link Bridge}, D-102); its outs come back as {@code out <name> <value>}
 *       effects.
 * </ul>
 * While a call runs, {@link Players} asks the game who is on the server: {@code ask <call> players}.
 * A state is written as the game's data writes it: {@code mymod:lamp[lit=true]}. While a call runs, the mod's code
 * may read the world: {@code ask <call> block <x> <y> <z>}, answered with the state there, and {@code ask <call>
 * block_entity <x> <y> <z>}, answered with {@code <type> <nbt>} for a mod's block entity there (binary NBT in
 * base64), else nothing; during a block entity's tick, {@code ask <call> ticking}, answered with its compound so.
 * The answer is {@code return <call> <result> <effect>...}: the result {@code pass} (an event's), {@code fail},
 * {@code success}, {@code success_server}, {@code consume}, or {@code error} with why as its first effect; the
 * effects, in order, all to the player of the call (the new one for a respawn):
 * <ul>
 *   <li>{@code attribute <id> <base>}: the player's attribute has a new base value;
 *   <li>{@code health <health>};
 *   <li>{@code hand <main|off> <item> <count>}: the hand holds that now (count 0: nothing);
 *   <li>{@code sound <id> <source> <x> <y> <z> <volume> <pitch>}: the source is SoundSource's ordinal;
 *   <li>{@code overlay <json>} and {@code tell <json>}: a text component over the hotbar, or in chat;
 *   <li>{@code block <x> <y> <z> <flags> <state>}: {@code Level.setBlock};
 *   <li>{@code drop <x> <y> <z> <item> <count>}: {@code Block.popResource};
 *   <li>{@code schedule <x> <y> <z> <block> <delay>}: {@code scheduleTick};
 *   <li>{@code placement <state>} or {@code placement none}: the state a placed block takes, or no placement;
 *   <li>{@code block_entity <x> <y> <z> <nbt>}: what the block entity there saves now, binary NBT in base64
 *       ({@link BlockEntities});
 *   <li>{@code net <uuid> <hex>}: a mod's payload for that player ({@link Net}), whoever the call's player is;
 *   <li>{@code tell_to <uuid> <json>}: a line in that player's chat, whoever the call's player is: what a command
 *       said from a mod's own thread after its call (D-281);
 *   <li>{@code slots <SNBT>}: what a payload's code moved among the player's 36 inventory slots and the open crafting
 *       grid ({@link PlayerMenus}, D-166): {@code Items} (the slots as they are, 0 to 35 then the grid's cells from 36)
 *       and {@code Before} (as the game had them).
 * </ul>
 */
public final class Server {
    /** A player's fields in a call. */
    /** The fields a player takes in a call (runtime.rs's {@code PLAYER_FIELDS}). */
    static final int PLAYER = 19;
    private static final Map<Identifier, Holder<Attribute>> ATTRIBUTES = namedAttributes();
    private static List<String> effects;
    private static String call;
    // The thread the call runs on: only it may ask the game. A mod's own thread (REI's reload, D-215) that asked while a
    // call ran would read the call's lines from the game's channel and hang there.
    private static Thread callThread;
    private static Path world;
    private static SavedDataStorage storage;
    private static List<String> announcedItems = List.of();
    private static volatile List<String> announcedEvents = List.of();
    private static List<String> announcedBlocks = List.of();

    private Server() {}

    /** Something a mod's code did, for the server to do; outside a call there is nobody to tell. */
    public static void effect(String effect) {
        if (effects != null) {
            effects.add(effect);
        } else {
            Host.send("log", "a mod did something on the server outside a call: " + effect);
        }
    }

    /** The server call running, by its number; null between calls. */
    public static String currentCall() {
        return call;
    }

    /** Whether a server call is running on this thread: only then can Kiln ask the game. */
    public static boolean inCall() {
        return call != null && Thread.currentThread() == callThread;
    }

    /** The game's answer to {@code what}, asked during a call ({@code block <x> <y> <z>}). */
    public static String ask(String... what) {
        if (!inCall()) {
            throw new IllegalStateException("Kiln asks the game only during a server call, on its thread");
        }
        return Host.ask(call, what);
    }

    /** A server call's answer, as the {@code return} reply's fields. */
    static String[] call(String[] f) {
        call = f[1];
        callThread = Thread.currentThread();
        effects = new ArrayList<>();
        try {
            long gameTime = Long.parseLong(f[3]);
            // Horizon's allowance of 32 messages a player starts over after its last level's pass, before the server's
            // tick ends: what this call sends counts with the next tick's levels, so Kiln's count starts over here.
            if (f[0].equals("server_tick") && f[4].equals("end")) {
                Net.tickEnding();
            }
            // What mods sent players before, as much as this tick carries (D-234).
            Net.flush();
            SavedDataStorage storage = storage(Path.of(f[2]));
            Players.begin(f[1], gameTime, storage);
            net.minecraft.server.MinecraftServer.kiln$server().kiln$runTasks();
            String result = switch (f[0]) {
                case "use" -> use(f[4], f[5], player(f, 6, gameTime, storage));
                case "craft" -> craft(new ServerLevel(f[4], gameTime, storage), Integer.parseInt(f[5]), f, 6);
                case "join" -> join(player(f, 4, gameTime, storage));
                case "from_client" -> fromClient(f[4], player(f, 5, gameTime, storage));
                case "respawn" -> respawn(f[4].equals("1"), player(f, 5, gameTime, storage),
                        player(f, 5 + PLAYER, gameTime, storage));
                case "use_block" -> useBlock(position(f, 4), BlockState.kiln$parse(f[7]), f[8], f[9],
                        player(f, 10, gameTime, storage));
                case "random_tick" -> randomTick(new ServerLevel(f[4], gameTime, storage), position(f, 5),
                        BlockState.kiln$parse(f[8]));
                case "step_on" -> stepOn(position(f, 4), BlockState.kiln$parse(f[7]), player(f, 8, gameTime, storage));
                case "block_tick" -> scheduledTick(new ServerLevel(f[4], gameTime, storage), position(f, 5),
                        BlockState.kiln$parse(f[8]));
                case "neighbor" -> neighbor(new ServerLevel(f[4], gameTime, storage), position(f, 5),
                        BlockState.kiln$parse(f[8]), f[9].equals("1"));
                case "placement" -> placement(new ServerLevel(f[4], gameTime, storage), f);
                case "placed" -> placed(position(f, 4), BlockState.kiln$parse(f[7]), f[8], f[9],
                        player(f, 10, gameTime, storage));
                case "menu_button" -> menuButton(position(f, 4), Integer.parseInt(f[7]), player(f, 8, gameTime, storage));
                case "destroy" -> destroy(position(f, 4), BlockState.kiln$parse(f[7]), player(f, 8, gameTime, storage));
                case "changed" -> {
                    BlockEntities.changedNear(f[4], position(f, 5));
                    yield "pass";
                }
                case "block_entity_tick" -> blockEntityTick(new ServerLevel(f[4], gameTime, storage), position(f, 5),
                        BlockState.kiln$parse(f[8]), f[9], Long.parseLong(f[10]), f[11]);
                case "connect" -> connect(player(f, 4, gameTime, storage));
                case "disconnect" -> disconnect(player(f, 4, gameTime, storage));
                case "bridge" -> Bridge.server(f, gameTime, storage, (g, at) -> player(g, at, gameTime, storage));
                case "server_commands" -> ServerCommands.register(probe(gameTime, storage));
                case "server_command" -> command(Integer.parseInt(f[4]), f[5], player(f, 6, gameTime, storage));
                case "server_tick" -> TickEvents.fire(f[4],
                        f.length > 5 && !f[5].isEmpty() ? new ServerLevel(f[5], gameTime, storage) : null);
                default -> throw new IllegalArgumentException("unknown call " + f[0]);
            };
            BlockEntities.save();
            GameContainers.save();
            EnderChests.save();
            WorldItems.save();
            Attachments.callDone();
            storage.kiln$save();
            // A mod that began to listen during the call (a class whose loading registers a tick listener): the game
            // calls for those events from now on.
            List<String> heard = heardEvents();
            if (!heard.equals(announcedEvents)) {
                announcedEvents = heard;
                effects.add(String.join(" ", "listens", String.join(" ", heard)).strip());
            }
            List<String> reply = new ArrayList<>(List.of(f[1], result));
            reply.addAll(effects);
            return reply.toArray(String[]::new);
        } catch (RuntimeException | LinkageError e) {
            // A mod that calls what Kiln has no stand-in for: the game goes on as Horizon's own.
            if (System.getenv("KILN_TRACE") != null) {
                e.printStackTrace();
            }
            BlockEntities.drop();
            GameContainers.drop();
            Attachments.callDone();
            return new String[] {f[1], "error", e.toString()};
        } finally {
            Players.end();
            // A call that failed leaves the player's ender chest to the game as it is.
            EnderChests.drop();
            WorldItems.drop();
            effects = null;
            call = null;
            callThread = null;
        }
    }

    private static String use(String id, String handName, ServerPlayer player) {
        InteractionHand hand = handName.equals("off") ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        Hands before = new Hands(player);
        // Fabric's UseItemCallback first: a listener that doesn't pass takes the use, and the item's own doesn't run.
        InteractionResult result = UseItemCallback.EVENT.invoker().interact(player, player.level(), hand);
        if (result == InteractionResult.PASS) {
            result = Item.kiln$byId(id).use(player.level(), player, hand);
        }
        // ServerPlayerGameMode.useItem: the stack the use left in the hand; a creative player keeps the count.
        if (result instanceof InteractionResult.Success s && s.heldItemTransformedTo() != null) {
            player.setItemInHand(hand, s.heldItemTransformedTo());
        }
        ItemStack held = player.getItemInHand(hand);
        if (player.isCreative() && held != ItemStack.EMPTY) {
            held.setCount(hand == InteractionHand.MAIN_HAND ? before.mainCount : before.offCount);
        }
        before.changes(player);
        return name(result);
    }

    /**
     * A crafting grid of {@code size} by {@code size} (its stacks as SNBT from {@code f[at]}, row by row, empty for
     * none) that Horizon's own recipes don't make: {@code RecipeManager.getRecipeFor(CRAFTING)} over the mods'
     * crafting recipes of their own types (D-255), each matched and assembled by its mod's code. The first that makes
     * something says so: {@code out recipe <id>}, {@code out result <stack>}.
     */
    private static String craft(ServerLevel level, int size, String[] f, int at) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < size * size; i++) {
            String text = at + i < f.length ? f[at + i] : "";
            stacks.add(text.isEmpty() ? ItemStack.EMPTY : ItemStack.kiln$fromSnbt(text));
        }
        net.minecraft.world.item.crafting.CraftingInput input =
                net.minecraft.world.item.crafting.CraftingInput.of(size, size, stacks);
        if (input.isEmpty()) {
            return "pass";
        }
        for (net.minecraft.world.item.crafting.RecipeHolder<?> holder : Recipes.modRecipes()) {
            if (!(holder.value() instanceof net.minecraft.world.item.crafting.CraftingRecipe recipe)
                    || !recipe.matches(input, level)) {
                continue;
            }
            ItemStack made = recipe.assemble(input);
            if (made != null && !made.isEmpty()) {
                effects.add("out recipe " + holder.id().identifier());
                effects.add("out result " + made.kiln$snbt());
                return "pass";
            }
        }
        return "pass";
    }

    private static String join(ServerPlayer player) {
        Hands before = new Hands(player);
        ServerEntityEvents.ENTITY_LOAD.invoker().onLoad(player, player.level());
        before.changes(player);
        return "pass";
    }

    /** Fabric's connection made then ready, at the player's first tick: the joining sync of most mods goes here. */
    private static String connect(ServerPlayer player) {
        Hands before = new Hands(player);
        // Fabric's configuration first (D-199): Horizon's own carries no mod's payloads, so its events run here, and
        // what they send reaches the window ahead of play's (one call's effects leave in order).
        ServerConfigurationPacketListenerImpl configuring = new ServerConfigurationPacketListenerImpl(player);
        ServerConfigurationConnectionEvents.BEFORE_CONFIGURE.invoker().onSendConfiguration(configuring,
                MinecraftServer.kiln$server());
        ServerConfigurationConnectionEvents.CONFIGURE.invoker().onSendConfiguration(configuring,
                MinecraftServer.kiln$server());
        // The game's PlayerList.placeNewPlayer, the mods' mixins in it (D-102): Fabric's INIT in it, JOIN after.
        PlayerList players = MinecraftServer.kiln$server().getPlayerList();
        players.placeNewPlayer(new Connection(null), player, new CommonListenerCookie(null, 0, null, false));
        // The synced attachments of the player and their level, before the mods' JOIN (D-199).
        Attachments.joined(player);
        ServerGamePacketListenerImpl connection = players.kiln$listener() != null ? players.kiln$listener()
                : new ServerGamePacketListenerImpl(player);
        ServerPlayConnectionEvents.JOIN.invoker().onPlayReady(connection, Net.toPlayer(player),
                MinecraftServer.kiln$server());
        before.changes(player);
        return "pass";
    }

    /** The player left: what the mods change on them goes nowhere, a payload for another player goes. */
    private static String disconnect(ServerPlayer player) {
        player.kiln$quiet();
        Net.forget(player.getUUID());
        ServerPlayConnectionEvents.DISCONNECT.invoker().onPlayDisconnect(new ServerGamePacketListenerImpl(player),
                MinecraftServer.kiln$server());
        // Then the game's PlayerList.remove, the mods' mixins in it (D-102).
        MinecraftServer.kiln$server().getPlayerList().remove(player);
        return "pass";
    }

    /** A player's command for the mods' server commands ({@link ServerCommands}): what it does to them is the call's. */
    private static String command(int permission, String line, ServerPlayer player) {
        Hands before = new Hands(player);
        String result = ServerCommands.run(permission, line, player);
        before.changes(player);
        // A menu the command opened (an ender chest's, a crafting table's anywhere) is the game's own menu, shown with
        // its clicks (D-216); one Kiln doesn't show yet is said once a menu's class (D-209).
        CommandMenus.show(player, "/" + line);
        return result;
    }

    /** A player for the mods' command requirements to be tried with: nobody, whose changes go nowhere. */
    private static ServerPlayer probe(long gameTime, SavedDataStorage storage) {
        ServerPlayer probe = new ServerPlayer(new UUID(0, 0), "", new ServerLevel("minecraft:overworld", gameTime, storage),
                0, 0, 0, 0, 20);
        probe.kiln$quiet();
        return probe;
    }

    /** A player's message for the mods' server receivers ({@link Net}): what they do to the player is the call's. */
    private static String fromClient(String hex, ServerPlayer player) {
        Hands before = new Hands(player);
        // The menu the game has the player in, for the mods that move their items (D-166).
        PlayerMenus.Open menu = PlayerMenus.open(player);
        // Or a mod's menu its own screen shows (D-330): the server's, kept while the screen is open.
        ModMenus.attach(player);
        String result;
        try {
            result = Net.fromClient(hex, player);
        } finally {
            if (menu != null) {
                menu.close();
            }
        }
        before.changes(player);
        return result;
    }

    /** The old player is the one who died: what the mods' code does to them goes nowhere. */
    private static String respawn(boolean alive, ServerPlayer old, ServerPlayer player) {
        old.kiln$quiet();
        if (!alive) {
            Attachments.died(old, player);
        }
        Hands before = new Hands(player);
        // The game's PlayerList.respawn, ServerPlayer.restoreFrom in it, the mods' mixins in both (D-102): Fabric's
        // COPY_FROM in restoreFrom, ENTITY_LOAD and AFTER_RESPAWN after it.
        PlayerList players = MinecraftServer.kiln$server().getPlayerList();
        players.kiln$respawning(player);
        players.respawn(old, alive, alive ? Entity.RemovalReason.CHANGED_DIMENSION : Entity.RemovalReason.KILLED);
        Attachments.joined(player);
        before.changes(player);
        return "pass";
    }

    /**
     * ServerPlayerGameMode.useItemOn: Fabric's UseBlockCallback first, for any block (a listener that doesn't pass takes
     * the click); then, for a mod's block, the item's use on it and, for the main hand, the use without it. The game's
     * own blocks have no use here (they pass): Horizon's runs.
     */
    private static String useBlock(BlockPos pos, BlockState state, String face, String handName, ServerPlayer player) {
        InteractionHand hand = handName.equals("off") ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        Direction direction = Direction.byName(face);
        if (direction == null) {
            direction = Direction.UP;
        }
        Vec3 at = Vec3.atCenterOf(pos).add(direction.getStepX() * 0.5, direction.getStepY() * 0.5,
                direction.getStepZ() * 0.5);
        BlockHitResult hit = new BlockHitResult(at, direction, pos, false);
        Hands before = new Hands(player);
        InteractionResult result = UseBlockCallback.EVENT.invoker().interact(player, player.level(), hand, hit);
        if (result == InteractionResult.PASS) {
            result = state.useItemOn(player.getItemInHand(hand), player.level(), player, hand, hit);
            if (result instanceof InteractionResult.TryEmptyHandInteraction && hand == InteractionHand.MAIN_HAND) {
                result = state.useWithoutItem(player.level(), player, hit);
            }
        }
        // Then the held item's use on the block (ServerPlayerGameMode.useItemOn's last step), for a mod's item that
        // has one (D-255): the game's own items' are Horizon's, which runs them when this passes.
        ItemStack held = player.getItemInHand(hand);
        if ((result == InteractionResult.PASS || result instanceof InteractionResult.TryEmptyHandInteraction)
                && !held.isEmpty() && overridesUseOn(held.getItem().getClass())) {
            InteractionResult used = held.getItem().useOn(new UseOnContext(player, hand, hit));
            result = used != null ? used : InteractionResult.PASS;
        }
        before.changes(player);
        if (player.kiln$openedMenu() != null && ModMenus.opened(player)) {
            // A mod's menu with a screen of its own: Kiln's client shows the mod's screen (D-330).
        } else if (player.kiln$openedMenu() != null) {
            BlockEntity opened = player.level().getBlockEntity(pos);
            // A menu a mod's code opened over one of the game's containers lays out no block's slots of a mod.
            Menus.opened(player.kiln$openedMenu(), player.getInventory(),
                    GameContainers.isGame(opened) ? null : opened);
        }
        return name(result);
    }

    private static String randomTick(ServerLevel level, BlockPos pos, BlockState state) {
        state.randomTick(level, pos, level.getRandom());
        return "pass";
    }

    private static String stepOn(BlockPos pos, BlockState state, ServerPlayer player) {
        Hands before = new Hands(player);
        state.getBlock().stepOn(player.level(), pos, state, player);
        before.changes(player);
        return "pass";
    }

    private static String scheduledTick(ServerLevel level, BlockPos pos, BlockState state) {
        state.tick(level, pos, level.getRandom());
        return "pass";
    }

    /** Horizon doesn't say which block changed: the neighbour handed over is air. */
    private static String neighbor(ServerLevel level, BlockPos pos, BlockState state, boolean moved) {
        state.handleNeighborChanged(level, pos, Blocks.AIR, null, moved);
        return "pass";
    }

    /** {@code getStateForPlacement} with the game's {@code BlockPlaceContext}; Horizon names no placer. */
    private static String placement(ServerLevel level, String[] f) {
        BlockPos pos = position(f, 5);
        BlockState state = BlockState.kiln$parse(f[8]);
        Direction face = Direction.byName(f[9]);
        Vec3 hitAt = new Vec3(Double.parseDouble(f[10]), Double.parseDouble(f[11]), Double.parseDouble(f[12]));
        BlockHitResult hit = new BlockHitResult(hitAt, face == null ? Direction.UP : face, position(f, 13), false);
        ItemStack stack = f[19].isEmpty() ? ItemStack.EMPTY : new ItemStack(Item.kiln$byId(f[19]));
        BlockPlaceContext context = new BlockPlaceContext(
                level, null, InteractionHand.MAIN_HAND, stack, hit, Float.parseFloat(f[16]), Float.parseFloat(f[17]),
                f[18].equals("1"), pos, f[20].equals("1"));
        BlockState placed = state.getBlock().getStateForPlacement(context);
        effects.add("placement " + (placed == null ? "none" : placed.kiln$text()));
        return "pass";
    }

    private static String placed(BlockPos pos, BlockState state, String item, String count, ServerPlayer player) {
        Hands before = new Hands(player);
        // As the game does: the block is set (onPlace, where it was air), then the player who placed it is told of.
        state.onPlace(player.level(), pos, Blocks.AIR.defaultBlockState(), false);
        state.getBlock().setPlacedBy(player.level(), pos, state, player, stack(item, count));
        before.changes(player);
        return "pass";
    }

    /**
     * A player pressed a menu button of Kiln's on the screen of the mod's block entity at {@code pos} (Horizon's
     * {@code native_menu_button}): a machine's side panel (D-214), whose change goes through the mod's own payload.
     */
    private static String menuButton(BlockPos pos, int id, ServerPlayer player) {
        BlockEntity entity = player.level().getBlockEntity(pos);
        if (entity == null || !MachineSides.button(entity, player, id)) {
            Host.send("log", "menu button " + id + " at " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " does nothing");
        }
        return "pass";
    }

    private static String destroy(BlockPos pos, BlockState state, ServerPlayer player) {
        Hands before = new Hands(player);
        state.getBlock().playerWillDestroy(player.level(), pos, state, player);
        before.changes(player);
        return "pass";
    }

    /** {@code Level.tickBlockEntities} for a mod's block entity: its block's ticker for the state it is in, if any. */
    @SuppressWarnings("unchecked")
    private static String blockEntityTick(ServerLevel level, BlockPos pos, BlockState state, String type, long token,
            String saved) {
        BlockEntity entity = BlockEntities.handed(level, pos, state, type, token, saved);
        if (entity != null && !entity.isRemoved() && state.getBlock() instanceof EntityBlock block) {
            BlockEntityTicker<BlockEntity> ticker =
                    block.getTicker(level, state, (BlockEntityType<BlockEntity>) entity.getType());
            if (ticker != null) {
                ticker.tick(level, pos, state, entity);
            }
        }
        return "pass";
    }

    private static BlockPos position(String[] f, int at) {
        return new BlockPos(Integer.parseInt(f[at]), Integer.parseInt(f[at + 1]), Integer.parseInt(f[at + 2]));
    }

    /** What a player held, and their experience, before a call: to tell what the mod's code changed. */
    private static final class Hands {
        final ItemStack main;
        final ItemStack off;
        final int mainCount;
        final int offCount;
        final String mainWhole;
        final String offWhole;
        final int level;
        final float progress;
        final int total;

        Hands(ServerPlayer player) {
            main = player.getMainHandItem();
            off = player.getOffhandItem();
            mainCount = main.getCount();
            offCount = off.getCount();
            mainWhole = main.kiln$snbt();
            offWhole = off.kiln$snbt();
            level = player.experienceLevel;
            progress = player.experienceProgress;
            total = player.totalExperience;
        }

        void changes(ServerPlayer player) {
            changed(player.getMainHandItem(), main, mainCount, mainWhole, "main");
            changed(player.getOffhandItem(), off, offCount, offWhole, "off");
            if (player.experienceLevel != level || player.experienceProgress != progress
                    || player.totalExperience != total) {
                effects.add("xp " + player.experienceLevel + " " + player.experienceProgress + " "
                        + player.totalExperience);
            }
        }
    }

    /** The ids of the items the mods registered whose class has its own {@code use}, sorted. */
    static List<String> usableItems() {
        List<String> ids = new ArrayList<>();
        for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
            if (overridesUse(BuiltInRegistries.ITEM.getValue(id).getClass())) {
                ids.add(id.toString());
            }
        }
        ids.sort(null);
        return ids;
    }

    /**
     * The server events the mods listen to, as calls name them: {@code join}, {@code respawn}, {@code use_item}
     * (every item's use: Fabric's UseItemCallback), {@code use_block} (every block's use: UseBlockCallback),
     * {@code payload}, {@code connect} and {@code disconnect}, and the
     * tick events ({@link TickEvents#heard}).
     */
    static List<String> heardEvents() {
        List<String> events = new ArrayList<>();
        if (UseItemCallback.EVENT.kiln$heard()) {
            events.add("use_item");
        }
        if (UseBlockCallback.EVENT.kiln$heard()) {
            events.add("use_block");
        }
        // The mods' items with a use on blocks of their own (Item.useOn, D-255): a click on any block with one.
        for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
            if (overridesUseOn(BuiltInRegistries.ITEM.getValue(id).getClass())) {
                events.add("use_on:" + id);
            }
        }
        // How many mods register server commands: the game asks for them again when more do.
        int commandMods = net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.kiln$listeners();
        // A mod may register its commands by a mixin in the game's Commands constructor instead (Carpet's
        // Commands_customCommandsMixin, D-313): it counts as one more.
        if (!Mixins.mixinsInto("net.minecraft.commands.Commands", "<init>", null).isEmpty()) {
            commandMods++;
        }
        if (commandMods > 0) {
            events.add("commands:" + commandMods);
        }
        if (ServerEntityEvents.ENTITY_LOAD.kiln$heard()) {
            events.add("join");
        }
        if (ServerEntityEvents.ENTITY_LOAD.kiln$heard() || ServerPlayerEvents.COPY_FROM.kiln$heard()
                || ServerPlayerEvents.AFTER_RESPAWN.kiln$heard()) {
            events.add("respawn");
        }
        if (Net.receivesFromClients()) {
            events.add("payload");
        }
        if (ServerPlayConnectionEvents.INIT.kiln$heard() || ServerPlayConnectionEvents.JOIN.kiln$heard()
                || ServerConfigurationConnectionEvents.BEFORE_CONFIGURE.kiln$heard()
                || ServerConfigurationConnectionEvents.CONFIGURE.kiln$heard() || Attachments.anySynced()) {
            events.add("connect");
        }
        if (ServerPlayConnectionEvents.DISCONNECT.kiln$heard()) {
            events.add("disconnect");
        }
        TickEvents.heard(events);
        // Tasks handed to the server and not run yet (MinecraftServer.execute, D-291): the server's next tick runs them.
        if (net.minecraft.server.MinecraftServer.kiln$server().kiln$tasksWaiting() && !events.contains("server_tick_end")) {
            events.add("server_tick_end");
        }
        // Kiln's own calls a mod's mixin needs (PlayerList.placeNewPlayer at connect...: Kiln's Mixin bridge, D-102).
        Bridge.heard(events);
        return events;
    }

    /**
     * A task was handed to the server outside its calls (MinecraftServer.execute from a mod's own thread: VeinMiner's
     * breaks of the rest of a vein, D-291): the game is to call at the server's next tick's end, where the task runs, so
     * {@code server_tick_end} is said heard until the call that runs it is done.
     */
    public static synchronized void tasksWaiting() {
        List<String> events = announcedEvents;
        if (events.contains("server_tick_end")) {
            return;
        }
        List<String> now = new ArrayList<>(events);
        now.add("server_tick_end");
        announcedEvents = List.copyOf(now);
        Host.send("listens", now.toArray(String[]::new));
    }

    /**
     * After a mod's entrypoint ran: the items with a use ({@code items <id>...}) and the events heard ({@code
     * listens <event>...}), each when it changed, so the server calls only for those.
     */
    static void announce() {
        List<String> ids = usableItems();
        if (!ids.equals(announcedItems)) {
            announcedItems = ids;
            Host.send("items", ids.toArray(String[]::new));
        }
        List<String> events = heardEvents();
        if (!events.equals(announcedEvents)) {
            announcedEvents = events;
            Host.send("listens", events.toArray(String[]::new));
        }
        Recipes.prepare();
        // The components the mods' items have, for the game's next start (D-230).
        ItemFacts.write();
        List<String> blocks = blocksWithBehaviour();
        if (!blocks.equals(announcedBlocks)) {
            announcedBlocks = blocks;
            Host.send("blocks", blocks.toArray(String[]::new));
        }
    }

    /**
     * The blocks the mods registered with code of their own, each as {@code <id> <what>[,<what>] [<block entity
     * type>]}: {@code use}
     * ({@code useItemOn} or {@code useWithoutItem}), {@code random} ({@code randomTick}), {@code step} ({@code
     * stepOn}), {@code tick}, {@code neighbor} ({@code neighborChanged}), {@code placement} ({@code
     * getStateForPlacement}), {@code placed} ({@code setPlacedBy}), {@code destroy} ({@code playerWillDestroy}),
     * {@code entity} (an {@code EntityBlock}'s block entity, of the type named after) and {@code ticks} (its ticker,
     * for a state of the block on the server). The server calls only for those. A block entity that is a {@code
     * Container} has its slots named last: {@code <count>;<down>;<up>;<north>;<south>;<west>;<east>;<in>;<out>}, the
     * slots each face reaches, those a hopper may put into and take from, comma-separated.
     */
    static List<String> blocksWithBehaviour() {
        List<String> found = new ArrayList<>();
        for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
            Class<?> c = BuiltInRegistries.BLOCK.getValue(id).getClass();
            List<String> what = new ArrayList<>();
            if (declares(c, "useItemOn") || declares(c, "useWithoutItem")) {
                what.add("use");
            }
            if (declares(c, "randomTick")) {
                what.add("random");
            }
            if (declares(c, "stepOn")) {
                what.add("step");
            }
            if (declares(c, "tick")) {
                what.add("tick");
            }
            if (declares(c, "neighborChanged")) {
                what.add("neighbor");
            }
            if (declares(c, "getStateForPlacement")) {
                what.add("placement");
            }
            if (declares(c, "setPlacedBy") || declares(c, "onPlace")) {
                what.add("placed");
            }
            if (declares(c, "playerWillDestroy")) {
                what.add("destroy");
            }
            String bucket = liquidBucket(BuiltInRegistries.BLOCK.getValue(id));
            if (bucket != null) {
                what.add("bucket=" + bucket);
            }
            String type = blockEntity(BuiltInRegistries.BLOCK.getValue(id), what);
            if (!what.isEmpty()) {
                found.add(id + " " + String.join(",", what) + (type == null ? "" : " " + type));
            }
        }
        found.sort(null);
        return found;
    }

    /**
     * The type of the block entity {@code block} makes, when it is a registered one: {@code entity} goes into {@code
     * what}, and {@code ticks} when a state of the block has a ticker on the server.
     */
    @SuppressWarnings("unchecked")
    private static String blockEntity(Block block, List<String> what) {
        if (!(block instanceof EntityBlock maker)) {
            return null;
        }
        BlockEntity entity;
        try {
            entity = maker.newBlockEntity(BlockPos.ZERO, block.defaultBlockState());
        } catch (RuntimeException | LinkageError e) {
            Host.send("log", block.kiln$id() + " makes no block entity in Kiln: " + e);
            return null;
        }
        Identifier type = entity == null ? null : BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(entity.getType());
        if (type == null) {
            return null;
        }
        what.add("entity");
        ServerLevel level = new ServerLevel("minecraft:overworld", 0, null);
        for (BlockState state : block.getStateDefinition().getPossibleStates()) {
            try {
                if (maker.getTicker(level, state, (BlockEntityType<BlockEntity>) entity.getType()) != null) {
                    what.add("ticks");
                    break;
                }
            } catch (RuntimeException | LinkageError e) {
                Host.send("log", block.kiln$id() + "'s ticker fails in Kiln: " + e);
                break;
            }
        }
        return entity instanceof Container container ? type + " " + slots(container) : type.toString();
    }

    /** Items a hopper's offer is tried with: a slot that takes any of them is one hoppers may fill. */
    private static final List<Item> PROBES = List.of(Items.COBBLESTONE, Items.COAL, Items.IRON_INGOT);

    /**
     * A container's slots as Horizon's mod containers say them: its count, the slots each face reaches
     * ({@code getSlotsForFace}; every slot for a plain container), and the slots a hopper may put into ({@code
     * canPlaceItemThroughFace} for any probe item) and take from ({@code canTakeItemThroughFace}).
     */
    private static String slots(Container container) {
        int size = container.getContainerSize();
        List<String> parts = new ArrayList<>(List.of(Integer.toString(size)));
        java.util.Set<Integer> in = new java.util.TreeSet<>();
        java.util.Set<Integer> out = new java.util.TreeSet<>();
        for (Direction face : Direction.values()) {
            int[] reached = container instanceof WorldlyContainer worldly
                    ? worldly.getSlotsForFace(face) : java.util.stream.IntStream.range(0, size).toArray();
            List<String> named = new ArrayList<>();
            for (int slot : reached) {
                named.add(Integer.toString(slot));
                for (Item probe : PROBES) {
                    ItemStack stack = new ItemStack(probe);
                    if (container instanceof WorldlyContainer worldly
                            ? worldly.canPlaceItemThroughFace(slot, stack, face) : container.canPlaceItem(slot, stack)) {
                        in.add(slot);
                    }
                    if (!(container instanceof WorldlyContainer worldly) || worldly.canTakeItemThroughFace(slot, stack, face)) {
                        out.add(slot);
                    }
                }
            }
            parts.add(String.join(",", named));
        }
        parts.add(String.join(",", in.stream().map(String::valueOf).toList()));
        parts.add(String.join(",", out.stream().map(String::valueOf).toList()));
        return String.join(";", parts);
    }

    /**
     * A mod's liquid block (D-198): the bucket of its fluid, whose source is this block, or null. Horizon's fluids are
     * water and lava; a mod's liquid stands in the world as a block of its own, which its bucket places and the empty
     * bucket takes back (horizon.rs), and doesn't flow.
     */
    private static String liquidBucket(Block block) {
        if (!(block instanceof net.minecraft.world.level.block.LiquidBlock liquid) || liquid.fluid == null
                || block.kiln$id().getNamespace().equals("minecraft")) {
            return null;
        }
        try {
            Item bucket = liquid.fluid.getSource().getBucket();
            Identifier id = BuiltInRegistries.ITEM.getKey(bucket);
            return bucket == null || bucket == Items.AIR || id == null ? null : id.toString();
        } catch (RuntimeException | LinkageError e) {
            Host.send("log", block.kiln$id() + "'s bucket isn't known in Kiln: " + e);
            return null;
        }
    }

    /** Whether {@code c} or a superclass below Kiln's Block declares a method {@code name}. */
    private static boolean declares(Class<?> c, String name) {
        for (Class<?> k = c; k != null && k != Block.class; k = k.getSuperclass()) {
            for (java.lang.reflect.Method m : k.getDeclaredMethods()) {
                if (m.getName().equals(name)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether a mod's own class (not one of Kiln's stand-ins) overrides {@code Item.useOn}. */
    private static boolean overridesUseOn(Class<?> c) {
        try {
            Class<?> declaring = c.getMethod("useOn", UseOnContext.class).getDeclaringClass();
            return declaring != Item.class && !declaring.getName().startsWith("net.minecraft.");
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    private static boolean overridesUse(Class<?> c) {
        try {
            return c.getMethod("use", Level.class, Player.class, InteractionHand.class).getDeclaringClass() != Item.class;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    /** The folder of the world the integrated server runs, as its last call said; null before its first call. */
    public static Path worldFolder() {
        return world;
    }

    /** Kiln's own: the open world's storage, none before a world is open (D-328: a level made without one asks it). */
    public static SavedDataStorage worldStorage() {
        return storage;
    }

    /** The integrated server's world folder as the window's tick names it (D-327); empty out of single player. */
    private static volatile String windowWorld = "";

    /** Kiln's runtime: the window's tick named the single-player world's folder ({@code world}, D-327). */
    public static void windowWorld(String folder) {
        windowWorld = folder == null ? "" : folder;
    }

    /**
     * The world's saved data for {@code MinecraftServer.getDataStorage} (D-327): the window's single-player world's
     * as soon as the window names it (Fabric's {@code SERVER_STARTED} runs before the server's first call, and
     * Waystones keeps its waystones from there), else the one the last call opened; null when neither is known.
     */
    public static SavedDataStorage openStorage() {
        String folder = windowWorld;
        if (!folder.isEmpty()) {
            return storage(Path.of(folder));
        }
        synchronized (Server.class) {
            return storage;
        }
    }

    /** The world's storage: the one open, or a new one when the world changed (the old one written first). */
    private static synchronized SavedDataStorage storage(Path folder) {
        if (!folder.equals(world)) {
            if (storage != null) {
                Attachments.forget();
                MixinFields.forget();
                storage.kiln$save();
            }
            world = folder;
            storage = new SavedDataStorage(folder.resolve("kiln").resolve("data"));
            BlockEntities.forget();
        }
        return storage;
    }

    /** The player described by the {@value #PLAYER} fields from {@code at}, in their dimension's level. */
    private static ServerPlayer player(String[] f, int at, long gameTime, SavedDataStorage storage) {
        ServerLevel level = new ServerLevel(f[at + 2], gameTime, storage);
        ServerPlayer player = new ServerPlayer(UUID.fromString(f[at]), f[at + 1], level, Double.parseDouble(f[at + 3]),
                Double.parseDouble(f[at + 4]), Double.parseDouble(f[at + 5]), Integer.parseInt(f[at + 6]),
                Float.parseFloat(f[at + 7]));
        // Each hand's stack whole when the game gave it (its damage, enchantments), else its item and count.
        ItemStack main = f[at + 17].isEmpty() ? stack(f[at + 8], f[at + 9]) : ItemStack.kiln$fromSnbt(f[at + 17]);
        ItemStack off = f[at + 18].isEmpty() ? stack(f[at + 10], f[at + 11]) : ItemStack.kiln$fromSnbt(f[at + 18]);
        player.kiln$setHands(main, off);
        for (String attribute : f[at + 12].split(";")) {
            String[] parts = attribute.split(" ");
            if (parts.length == 3) {
                player.kiln$setAttribute(attribute(Identifier.parse(parts[0])), Double.parseDouble(parts[1]),
                        Double.parseDouble(parts[2]));
            }
        }
        player.setShiftKeyDown(f[at + 13].equals("1"));
        player.kiln$experience(Integer.parseInt(f[at + 14]), Float.parseFloat(f[at + 15]), Integer.parseInt(f[at + 16]));
        // The player's own tick count, as vanilla's Entity.tickCount: the server's ticks (a new object is made each call, D-321).
        player.tickCount = MinecraftServer.kiln$server().getTickCount();
        Players.described(player);
        return player;
    }

    /** The attribute called {@code id}: Attributes' own, else a new one (the game has more than Kiln names). */
    private static Holder<Attribute> attribute(Identifier id) {
        return ATTRIBUTES.computeIfAbsent(id, i -> Holder.Reference.kiln$of(ResourceKey.create(Registries.ATTRIBUTE, i),
                new Attribute("attribute.name." + i.getPath(), 0.0) {}));
    }

    @SuppressWarnings("unchecked")
    private static Map<Identifier, Holder<Attribute>> namedAttributes() {
        Map<Identifier, Holder<Attribute>> named = new ConcurrentHashMap<>();
        for (Field field : Attributes.class.getFields()) {
            try {
                if (field.get(null) instanceof Holder<?> holder) {
                    holder.unwrapKey().ifPresent(k -> named.put(k.identifier(), (Holder<Attribute>) holder));
                }
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return named;
    }

    private static ItemStack stack(String item, String count) {
        int n = Integer.parseInt(count);
        return item.isEmpty() || n <= 0 ? ItemStack.EMPTY : new ItemStack(Item.kiln$byId(item), n);
    }

    /** A {@code hand} effect when the hand's stack isn't what the game gave, or its count changed. */
    /**
     * The hand's change: another item or count ({@code hand}), and the stack whole when its components changed too
     * ({@code held}: its damage, its enchantments).
     */
    private static void changed(ItemStack now, ItemStack before, int count, String whole, String hand) {
        boolean other = now != before || now.getCount() != count;
        if (other) {
            effects.add("hand " + hand + " " + now.getItem().kiln$id() + " " + now.getCount());
        }
        String nowWhole = now.kiln$snbt();
        if (!nowWhole.equals(whole) && !nowWhole.isEmpty()
                && (!other || nowWhole.contains("components:"))) {
            effects.add("held " + hand + " " + nowWhole);
        }
    }

    private static String name(InteractionResult result) {
        if (result instanceof InteractionResult.Success s) {
            return switch (s.swingSource()) {
                case PREDICTED -> "success";
                case SERVER_ONLY -> "success_server";
                case NONE -> "consume";
            };
        }
        return result instanceof InteractionResult.Fail ? "fail" : "pass";
    }
}
