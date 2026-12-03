package kiln.test.libraries;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ExtractItemDecorationsCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudStatusBarHeightRegistry;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.client.OptionInstance;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.ColorCollection;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.entries.SingleEntryContainerBase;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/** Fails to start unless Kiln's stand-ins give what the library mods of D-235 need. */
public final class Checks implements ClientModInitializer {
    /**
     * A loot entry of a mod's own type, as Bookshelf's {@code LootItemStack}: javac names {@code uniformFields} on this
     * class (it is inherited), so the call links only if the game's {@code UniformContainerBase} declares it.
     */
    static final class Stack extends SingleEntryContainerBase {
        static final MapCodec<Stack> CODEC = RecordCodecBuilder.mapCodec(i -> uniformFields(i).apply(i, Stack::new));

        Stack(int weight, int quality, Optional<Holder<LootItemCondition>> condition,
                Optional<Holder<LootItemFunction>> modifier) {
            super(weight, quality, condition, modifier);
        }
    }

    /** A holder of a library's own, as Puzzles Lib's {@code LazyHolder} extends the game's. */
    static final class Lazy extends Holder.Reference<Block> {
        Lazy(ResourceKey<Block> key) {
            super(Holder.Reference.Type.STAND_ALONE, null, key, null);
        }
    }

    /** A block of a mod's own on the game's chain, as Beautify's rope: {@code Rope.WATERLOGGED} is the chain's. */
    static final class Rope extends ChainBlock {
        static final Object WATERLOGGED_SEEN = Rope.WATERLOGGED;
    }

    @Override
    public void onInitializeClient() {
        gameNames();
        // Bookshelf: a loot entry's codec from the game's fields, read back with the game's defaults.
        Stack read = Stack.CODEC.codec().parse(JsonOps.INSTANCE, JsonParser.parseString("{\"weight\": 3}"))
                .getOrThrow(IllegalStateException::new);
        check(read.kiln$weight() == 3, "the entry's weight isn't 3");
        check(read.condition.isEmpty() && read.modifier.isEmpty(), "the entry has a condition or a modifier");

        // Puzzles Lib: its own holder, bound later.
        Lazy lazy = new Lazy(ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("kiln_test", "lazy")));
        check(!lazy.isBound(), "an unbound holder says it is bound");
        lazy.bindValue(Blocks.STONE);
        check(lazy.isBound() && lazy.value() == Blocks.STONE, "the holder didn't take its value");
        check(lazy.key().identifier().getPath().equals("lazy"), "the holder lost its key");

        // Puzzles Lib's events and the status bars' heights take a mod's listeners.
        ExtractItemDecorationsCallback.EVENT.register((graphics, font, stack, x, y) -> {});
        Identifier bar = Identifier.fromNamespaceAndPath("kiln_test", "bar");
        HudStatusBarHeightRegistry.addLeft(bar, player -> 10);
        check(HudStatusBarHeightRegistry.getElementHeight(bar) >= 0, "a bar's height is negative");

        // Open Parties and Claims: the server's tasks are the game's TickTask.
        AtomicBoolean ran = new AtomicBoolean();
        TickTask task = new TickTask(7, () -> ran.set(true));
        task.run();
        check(task.getTick() == 7 && ran.get(), "a TickTask didn't keep its tick or run");
        try {
            check(MinecraftServer.class.getMethod("wrapRunnable", Runnable.class).getReturnType() == TickTask.class,
                    "MinecraftServer.wrapRunnable doesn't return a TickTask");
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException("no MinecraftServer.wrapRunnable", e);
        }

        // The Lost Cities: a game block has the game's properties (only with the game's prepared resources).
        String resources = System.getProperty("kiln.resources", "");
        if (!resources.isEmpty() && Files.isRegularFile(Path.of(resources, "model-states.json"))) {
            BlockState vine = Blocks.VINE.defaultBlockState();
            check(!vine.getValue(VineBlock.WEST), "the game's vine faces west by default");
            check(vine.setValue(VineBlock.WEST, true).getValue(VineBlock.WEST), "the vine took no 'west'");
            System.err.println("Kiln Test Libraries: the game's vine has its properties");
        }
        System.err.println("Kiln Test Libraries: every library stand-in links");
    }

    /** D-265: what mods name at start: colour and copper collections, a mod's option, game classes only named. */
    private static void gameNames() {
        // Farmer's Delight: one value for each colour; the colours' names; a name with its colour.
        ColorCollection<String> wool = ColorCollection.create("wool");
        check(wool.asList().size() == 16 && wool.pick(DyeColor.RED).equals("wool"), "ColorCollection.create");
        check(ColorCollection.NAMES.lightBlue().equals("light_blue") && ColorCollection.VALUES.black() == DyeColor.BLACK,
                "ColorCollection.NAMES or VALUES");
        check(ColorCollection.prefixWithColor(wool).lightBlue().equals("light_blue_wool"), "prefixWithColor");
        check(ColorCollection.registerItems(wool, (id, color) -> null).asList().size() == 16, "registerItems");
        // Coolrain: the copper bulbs are the game's collection of weather states, unwaxed and waxed.
        check(Blocks.COPPER_BULB.asList().size() == 8 && Blocks.COPPER_BULB.weathering().unaffected() != null,
                "Blocks.COPPER_BULB isn't a collection of eight blocks");
        check(Rope.WATERLOGGED_SEEN != null, "a subclass of ChainBlock has no WATERLOGGED");
        // Crawl: an option of a mod's own, with the game's constructor.
        OptionInstance<Integer> own = new OptionInstance<>("kiln_test.own", value -> null, (caption, value) -> caption,
                new OptionInstance.IntRange(1, 5), 3, value -> {});
        check(own.get() == 3, "a mod's own option lost its value");
        // The classes a mod's static initialisers or entrypoints name.
        for (String name : new String[] {"net.minecraft.client.gui.screens.AlertScreen",
                "net.minecraft.client.gui.screens.achievement.StatsScreen",
                "net.minecraft.client.gui.screens.advancements.AdvancementsScreen",
                "net.minecraft.client.gui.screens.inventory.HangingSignEditScreen",
                "net.minecraft.client.gui.components.debug.DebugEntryNoop",
                "net.minecraft.client.particle.RisingParticle", "net.minecraft.client.model.geom.builders.UVPair",
                "net.minecraft.client.renderer.BindGroupLayouts",
                "net.minecraft.client.renderer.entity.ThrownItemRenderer",
                "net.minecraft.client.renderer.blockentity.state.EnchantTableRenderState"}) {
            try {
                Class.forName(name, false, Checks.class.getClassLoader());
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("library stand-in: no " + name, e);
            }
        }
        try {
            check(net.minecraft.client.Minecraft.class.getMethod("getEntityRenderDispatcher").getReturnType().getName()
                    .equals("net.minecraft.client.renderer.entity.EntityRenderDispatcher"),
                    "Minecraft.getEntityRenderDispatcher has another type");
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException("library stand-in: no Minecraft.getEntityRenderDispatcher", e);
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new IllegalStateException("library stand-in: " + what);
        }
    }
}
