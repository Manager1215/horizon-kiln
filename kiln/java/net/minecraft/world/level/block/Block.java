package net.minecraft.world.level.block;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Kiln's stand-in for {@code Block}. A mod's block is the mod's own subclass: Kiln runs its code where Horizon's
 * server reaches Horizon's block of the same id (the mod's data, carried by Horizon's import).
 */
public class Block extends BlockBehaviour implements net.fabricmc.fabric.api.block.v1.FabricBlock, ItemLike {
    /** Every block state, numbered (first, so it is there for any block made while the class loads). */
    public static final net.minecraft.core.IdMapper<net.minecraft.world.level.block.state.BlockState> BLOCK_STATE_REGISTRY = new net.minecraft.core.IdMapper<>();
    public static final int UPDATE_NEIGHBORS = 1;
    public static final int UPDATE_CLIENTS = 2;
    public static final int UPDATE_INVISIBLE = 4;
    public static final int UPDATE_IMMEDIATE = 8;
    public static final int UPDATE_KNOWN_SHAPE = 16;
    public static final int UPDATE_SUPPRESS_DROPS = 32;
    public static final int UPDATE_MOVE_BY_PISTON = 64;
    public static final int UPDATE_NONE = 4;
    public static final int UPDATE_ALL = 3;
    public static final int UPDATE_ALL_IMMEDIATE = 11;
    private static final Map<Block, Item> ITEMS = new ConcurrentHashMap<>();
    private static final Set<String> AIR = Set.of("minecraft:air", "minecraft:cave_air", "minecraft:void_air");
    private final ResourceKey<Block> id;
    protected final StateDefinition<Block, BlockState> stateDefinition;
    private BlockState defaultBlockState;

    /**
     * Fabric's: the enchanting power the block gives a table near it: one for a block of the game's
     * {@code enchantment_power_provider} tag, as Fabric's default (Jade shows it, D-324).
     */
    public float getProvidedEnchantmentPower(BlockState state, net.minecraft.world.level.BlockGetter level,
            net.minecraft.core.BlockPos pos) {
        return kiln.Tags.in(net.minecraft.tags.BlockTags.ENCHANTMENT_POWER_PROVIDER, this) ? 1.0F : 0.0F;
    }

    public Block(BlockBehaviour.Properties properties) {
        super(properties);
        if (properties.kiln$id() == null) {
            throw new NullPointerException("Block id not set");
        }
        this.id = properties.kiln$id();
        StateDefinition.Builder<Block, BlockState> builder = new StateDefinition.Builder<>(this);
        createBlockStateDefinition(builder);
        // One of the game's blocks has the game's properties its class here lacks, and the game's default (D-235).
        kiln.GameStates.complete(builder, id.identifier());
        this.stateDefinition = builder.kiln$create(values -> BlockState.kiln$of(this, values));
        registerDefaultState(kiln.GameStates.withDefaults(stateDefinition, stateDefinition.any(), id.identifier()));
        // Every state numbered as the game numbers them as blocks register (Kiln's order: as blocks are made; D-317).
        for (BlockState state : stateDefinition.getPossibleStates()) {
            BLOCK_STATE_REGISTRY.add(state);
        }
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {}

    /**
     * How well it stands an explosion (the game's). Horizon works its explosions out in Rust; a mod's mixin here
     * changes which blocks one breaks, through Kiln's Mixin bridge's {@code explosion_resistance} row (D-203).
     */
    public float getExplosionResistance() {
        return explosionResistance;
    }

    public StateDefinition<Block, BlockState> getStateDefinition() {
        return stateDefinition;
    }

    /**
     * Its default state. A game's block keeps the game's values for the properties Kiln's stand-in of its class doesn't
     * declare (a repeater's {@code facing}, a lectern's {@code has_book}, D-247): a mod's {@code setValue} on one finds
     * them, and the state goes to the game whole.
     */
    protected final void registerDefaultState(BlockState state) {
        this.defaultBlockState = kiln$withGameValues(state);
    }

    private BlockState kiln$withGameValues(BlockState state) {
        if (!"minecraft".equals(id.identifier().getNamespace())) {
            return state;
        }
        java.util.SortedMap<String, String> game = kiln.GameBlocks.defaults(id.identifier().toString());
        if (state.kiln$values().keySet().containsAll(game.keySet())) {
            return state;
        }
        java.util.SortedMap<String, String> values = new java.util.TreeMap<>(game);
        values.putAll(state.kiln$values());
        return BlockState.kiln$of(this, values);
    }

    public final BlockState defaultBlockState() {
        return defaultBlockState;
    }

    /** This block's default state with the values {@code other} has for the properties both have. */
    public final BlockState withPropertiesOf(BlockState other) {
        BlockState state = defaultBlockState;
        for (Property<?> property : other.getBlock().getStateDefinition().kiln$properties()) {
            if (state.hasProperty(property)) {
                state = copy(other, state, property);
            }
        }
        return state;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> property) {
        return to.setValue(property, from.getValue(property));
    }

    /** The state the block takes where it is placed: its default unless the block says otherwise. */
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState();
    }

    /** It was placed by {@code placer} from {@code stack}. */
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {}

    /** A player is about to break it; the state it was. */
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        return state;
    }

    /** An entity stands on the block (each tick it does). */
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {}

    /**
     * Vanilla's blocks whose item has another name (the game registers these items with the block's: wheat's is the
     * seeds, carrots' the carrot). Right Click Harvest takes one seed off a crop's drops by the block's item.
     */
    private static final Map<String, String> ITEM_NAMES = Map.ofEntries(
            Map.entry("minecraft:wheat", "minecraft:wheat_seeds"),
            Map.entry("minecraft:carrots", "minecraft:carrot"),
            Map.entry("minecraft:potatoes", "minecraft:potato"),
            Map.entry("minecraft:beetroots", "minecraft:beetroot_seeds"),
            Map.entry("minecraft:torchflower_crop", "minecraft:torchflower_seeds"),
            Map.entry("minecraft:pitcher_crop", "minecraft:pitcher_pod"),
            Map.entry("minecraft:pumpkin_stem", "minecraft:pumpkin_seeds"),
            Map.entry("minecraft:melon_stem", "minecraft:melon_seeds"),
            Map.entry("minecraft:cocoa", "minecraft:cocoa_beans"),
            Map.entry("minecraft:sweet_berry_bush", "minecraft:sweet_berries"),
            Map.entry("minecraft:cave_vines", "minecraft:glow_berries"),
            Map.entry("minecraft:redstone_wire", "minecraft:redstone"),
            Map.entry("minecraft:tripwire", "minecraft:string"));

    /**
     * Its item: a mod's block item, else the game's item of the same id when Kiln has met it (vanilla's blocks and
     * their items share ids, but for {@link #ITEM_NAMES}), else air.
     */
    @Override
    public Item asItem() {
        Item item = ITEMS.get(this);
        if (item != null) {
            return item;
        }
        net.minecraft.resources.Identifier id = kiln$id();
        String renamed = ITEM_NAMES.get(id.toString());
        if (renamed != null) {
            id = net.minecraft.resources.Identifier.parse(renamed);
        }
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)
                ? net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(id) : Items.AIR;
    }

    public static Block byItem(Item item) {
        return item instanceof BlockItem blockItem ? blockItem.getBlock() : Blocks.AIR;
    }

    /** {@code stack} dropped at {@code pos}, as a block drops what it gives. */
    public static void popResource(Level level, BlockPos pos, ItemStack stack) {
        if (!stack.isEmpty()) {
            level.kiln$drop(pos, stack);
        }
    }

    /** What {@code state} drops (its loot table, the game's), dropped at {@code pos}: where the game's rules run. */
    public static void dropResources(BlockState state, net.minecraft.world.level.LevelAccessor level, BlockPos pos,
            net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
        if (level instanceof Level at) {
            at.kiln$dropResources(pos, state);
        }
    }

    public static void dropResources(BlockState state, Level level, BlockPos pos) {
        level.kiln$dropResources(pos, state);
    }

    /** As the block broken by {@code breaker} with {@code tool} drops it: the game's loot table, without the tool. */
    public static void dropResources(BlockState state, Level level, BlockPos pos,
            net.minecraft.world.level.block.entity.BlockEntity blockEntity, Entity breaker, ItemStack tool) {
        level.kiln$dropResources(pos, state);
    }

    /** What {@code state} drops by its loot table, as the game draws it, mined with nothing (D-291). */
    public static java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.server.level.ServerLevel level,
            BlockPos pos, net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
        return kiln$drops(state, null);
    }

    /**
     * What {@code state} drops by its loot table, mined with {@code tool} (its enchantments: fortune, silk touch), as
     * the game draws it: Kiln asks the game ({@code block_drops <state> <tool>}, D-291). Right Click Harvest takes a
     * crop's drops so. Empty outside a server call.
     */
    public static java.util.List<ItemStack> getDrops(BlockState state, net.minecraft.server.level.ServerLevel level,
            BlockPos pos, net.minecraft.world.level.block.entity.BlockEntity blockEntity, Entity breaker,
            net.minecraft.world.item.ItemInstance tool) {
        return kiln$drops(state, tool instanceof ItemStack stack ? stack : null);
    }

    private static final Set<String> kiln$saidNoDrops = ConcurrentHashMap.newKeySet();

    private static java.util.List<ItemStack> kiln$drops(BlockState state, ItemStack tool) {
        java.util.List<ItemStack> drops = new java.util.ArrayList<>();
        if (state == null || !kiln.Server.inCall()) {
            return drops;
        }
        String answer = kiln.Server.ask("block_drops", state.kiln$text(),
                tool == null || tool.isEmpty() ? "-" : tool.kiln$snbt());
        if (answer == null || answer.isEmpty()) {
            if (!state.isAir() && kiln$saidNoDrops.add(state.kiln$text())) {
                kiln.Native.log("Block.getDrops: the game gives no drops for " + state.kiln$text());
            }
            return drops;
        }
        for (String snbt : answer.split("\u001e")) {
            ItemStack stack = ItemStack.kiln$fromSnbt(snbt);
            if (stack != null && !stack.isEmpty()) {
                drops.add(stack);
            } else if (kiln$saidNoDrops.add(snbt)) {
                kiln.Native.log("Block.getDrops: not a stack: " + snbt);
            }
        }
        return drops;
    }

    /** Its translation key: {@code block.<namespace>.<path>}. */
    public String getDescriptionId() {
        return "block." + kiln$id().getNamespace() + "." + kiln$id().getPath().replace('/', '.');
    }

    /** Its name, in the game's language. */
    public net.minecraft.network.chat.MutableComponent getName() {
        return net.minecraft.network.chat.Component.translatable(getDescriptionId());
    }

    /** Kiln's own: the id it was made with. */
    public Identifier kiln$id() {
        return id.identifier();
    }

    /** Kiln's own: its registry entry (a direct one for a block no mod registered). */
    public Holder<Block> kiln$holder() {
        return BuiltInRegistries.BLOCK.get(id.identifier())
                .filter(h -> h.value() == this)
                .<Holder<Block>>map(h -> h)
                .orElseGet(() -> Holder.direct(this));
    }

    private volatile Holder.Reference<Block> reference;

    /**
     * Its entry in the block registry, by its id: the registry's for a mod's block, one of its own for a game's (Kiln's
     * block registry holds the mods' only), so its tags are the game's.
     */
    public Holder.Reference<Block> builtInRegistryHolder() {
        Holder.Reference<Block> known = reference;
        if (known == null) {
            known = BuiltInRegistries.BLOCK.get(id.identifier()).filter(h -> h.value() == this)
                    .orElseGet(() -> Holder.Reference.kiln$of(id, this));
            reference = known;
        }
        return known;
    }

    /** Kiln's own: whether it is one of the game's airs. */
    public boolean kiln$isAir() {
        return AIR.contains(id.identifier().toString());
    }

    /** Kiln's own: the item a BlockItem made for this block. */
    public static void kiln$item(Block block, Item item) {
        ITEMS.putIfAbsent(block, item);
    }

    /**
     * Kiln's own: the block called {@code id}: a mod's when one registered it, else the game's, registered as Kiln
     * meets it (vanilla's registry has them all), as its own class where Kiln has it ({@link kiln.GameBlocks}).
     */
    public static Block kiln$byId(String id) {
        Blocks.kiln$load(); // outside the lock: the class's loading looks up the rest of the game's blocks
        return kiln$find(id);
    }

    private static synchronized Block kiln$find(String id) {
        Identifier name = Identifier.parse(id);
        if (BuiltInRegistries.BLOCK.containsKey(name)) {
            return BuiltInRegistries.BLOCK.getValue(name);
        }
        return net.minecraft.core.Registry.register(BuiltInRegistries.BLOCK, name, kiln.GameBlocks.make(name,
                BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, name))));
    }

    @Override
    public String toString() {
        return "Block{" + id.identifier() + "}";
    }
    /** A square column of the given width, centred, from {@code minY} to {@code maxY} (in sixteenths, as {@link #box}). */
    public static net.minecraft.world.phys.shapes.VoxelShape column(double sizeXZ, double minY, double maxY) {
        return column(sizeXZ, sizeXZ, minY, maxY);
    }

    public static net.minecraft.world.phys.shapes.VoxelShape column(double sizeX, double sizeZ, double minY, double maxY) {
        return box(8.0 - sizeX / 2.0, minY, 8.0 - sizeZ / 2.0, 8.0 + sizeX / 2.0, maxY, 8.0 + sizeZ / 2.0);
    }

    /**
     * The state as its neighbours shape it (a fence's arms, a stair's corner): as it is here, since the game shapes the
     * block by its neighbours when it is set (D-321: Carry On puts a carried block down with it).
     */
    public static net.minecraft.world.level.block.state.BlockState updateFromNeighbourShapes(
            net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.LevelAccessor level,
            net.minecraft.core.BlockPos pos) {
        return state;
    }

    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    /** A state's number ({@link #BLOCK_STATE_REGISTRY}); 0 for none, as the game's. */
    public static int getId(net.minecraft.world.level.block.state.BlockState state) {
        if (state == null) {
            return 0;
        }
        int id = BLOCK_STATE_REGISTRY.getId(state);
        return id == -1 ? 0 : id;
    }
    /** A box in sixteenths of a block, as the game cuts its blocks. */
    public static net.minecraft.world.phys.shapes.VoxelShape box(double p0, double p1, double p2, double p3, double p4, double p5) { return net.minecraft.world.phys.shapes.Shapes.box(p0 / 16.0, p1 / 16.0, p2 / 16.0, p3 / 16.0, p4 / 16.0, p5 / 16.0); }
    public void wasExploded(net.minecraft.server.level.ServerLevel p0, net.minecraft.core.BlockPos p1, net.minecraft.world.level.Explosion p2) { kiln.Missing.called("net.minecraft.world.level.block.Block.wasExploded"); }
    public void playerDestroy(net.minecraft.server.level.ServerLevel p0, net.minecraft.server.level.ServerPlayer p1, net.minecraft.core.BlockPos p2, net.minecraft.world.level.block.state.BlockState p3, net.minecraft.world.level.block.entity.BlockEntity p4, net.minecraft.world.item.ItemStack p5) { kiln.Missing.called("net.minecraft.world.level.block.Block.playerDestroy"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.core.Holder.Reference<net.minecraft.world.level.block.Block> builtInRegistryHolder;
    public net.minecraft.world.item.Item item;
    public static final java.lang.ThreadLocal<it.unimi.dsi.fastutil.objects.Object2ByteLinkedOpenHashMap<net.minecraft.world.level.block.Block.ShapePairKey>> OCCLUSION_CACHE = null;
    /** The state numbered {@code id}, or air's default, as the game's. */
    public static net.minecraft.world.level.block.state.BlockState stateById(int id) {
        net.minecraft.world.level.block.state.BlockState state = BLOCK_STATE_REGISTRY.byId(id);
        return state == null ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : state;
    }
    public static net.minecraft.world.level.block.state.BlockState pushEntitiesUp(net.minecraft.world.level.block.state.BlockState p0, net.minecraft.world.level.block.state.BlockState p1, net.minecraft.world.level.LevelAccessor p2, net.minecraft.core.BlockPos p3) { kiln.Missing.called("net.minecraft.world.level.block.Block.pushEntitiesUp"); return null; }
    public static net.minecraft.world.phys.shapes.VoxelShape cube(double p0) { kiln.Missing.called("net.minecraft.world.level.block.Block.cube"); return null; }
    public static net.minecraft.world.phys.shapes.VoxelShape boxZ(double p0, double p1, double p2) { return box(8.0 - p0 / 2.0, p1, 0.0, 8.0 + p0 / 2.0, p2, 16.0); }
    public static net.minecraft.world.phys.shapes.VoxelShape boxZ(double p0, double p1, double p2, double p3, double p4) { kiln.Missing.called("net.minecraft.world.level.block.Block.boxZ"); return null; }
    public static void updateOrDestroy(net.minecraft.world.level.block.state.BlockState p0, net.minecraft.world.level.block.state.BlockState p1, net.minecraft.world.level.LevelAccessor p2, net.minecraft.core.BlockPos p3, int p4) { kiln.Missing.called("net.minecraft.world.level.block.Block.updateOrDestroy"); }
    public static void updateOrDestroy(net.minecraft.world.level.block.state.BlockState p0, net.minecraft.world.level.block.state.BlockState p1, net.minecraft.world.level.LevelAccessor p2, net.minecraft.core.BlockPos p3, int p4, int p5) { kiln.Missing.called("net.minecraft.world.level.block.Block.updateOrDestroy"); }
    public static boolean isExceptionForConnection(net.minecraft.world.level.block.state.BlockState p0) { kiln.Missing.called("net.minecraft.world.level.block.Block.isExceptionForConnection"); return false; }
    public static boolean shouldRenderFace(net.minecraft.world.level.block.state.BlockState p0, net.minecraft.world.level.block.state.BlockState p1, net.minecraft.core.Direction p2) { kiln.Missing.called("net.minecraft.world.level.block.Block.shouldRenderFace"); return false; }
    public static boolean canSupportRigidBlock(net.minecraft.world.level.BlockGetter p0, net.minecraft.core.BlockPos p1) { kiln.Missing.called("net.minecraft.world.level.block.Block.canSupportRigidBlock"); return false; }
    public static boolean canSupportCenter(net.minecraft.world.level.LevelReader p0, net.minecraft.core.BlockPos p1, net.minecraft.core.Direction p2) { kiln.Missing.called("net.minecraft.world.level.block.Block.canSupportCenter"); return false; }
    public static boolean isFaceFull(net.minecraft.world.phys.shapes.VoxelShape p0, net.minecraft.core.Direction p1) { kiln.Missing.called("net.minecraft.world.level.block.Block.isFaceFull"); return false; }
    public static boolean isShapeFullBlock(net.minecraft.world.phys.shapes.VoxelShape p0) { kiln.Missing.called("net.minecraft.world.level.block.Block.isShapeFullBlock"); return false; }
    public void animateTick(net.minecraft.world.level.block.state.BlockState p0, net.minecraft.world.level.Level p1, net.minecraft.core.BlockPos p2, net.minecraft.util.RandomSource p3) { kiln.Missing.called("net.minecraft.world.level.block.Block.animateTick"); }
    public void destroy(net.minecraft.world.level.LevelAccessor p0, net.minecraft.core.BlockPos p1, net.minecraft.world.level.block.state.BlockState p2) { kiln.Missing.called("net.minecraft.world.level.block.Block.destroy"); }
    public boolean isPossibleToRespawnInThis(net.minecraft.world.level.block.state.BlockState p0) { kiln.Missing.called("net.minecraft.world.level.block.Block.isPossibleToRespawnInThis"); return false; }
    public void fallOn(net.minecraft.world.level.Level p0, net.minecraft.world.level.block.state.BlockState p1, net.minecraft.core.BlockPos p2, net.minecraft.world.entity.Entity p3, double p4) { kiln.Missing.called("net.minecraft.world.level.block.Block.fallOn"); }
    public float getBounceRestitution() { kiln.Missing.called("net.minecraft.world.level.block.Block.getBounceRestitution"); return 0.0F; }
    public float getFriction() { kiln.Missing.called("net.minecraft.world.level.block.Block.getFriction"); return 0.0F; }
    public float getSpeedFactor() { kiln.Missing.called("net.minecraft.world.level.block.Block.getSpeedFactor"); return 0.0F; }
    public float getJumpFactor() { kiln.Missing.called("net.minecraft.world.level.block.Block.getJumpFactor"); return 0.0F; }
    public void spawnDestroyByEntityParticles(net.minecraft.world.level.Level p0, net.minecraft.world.entity.Entity p1, net.minecraft.core.BlockPos p2, net.minecraft.world.level.block.state.BlockState p3) { kiln.Missing.called("net.minecraft.world.level.block.Block.spawnDestroyByEntityParticles"); }
    public void spawnDestroyParticles(net.minecraft.world.level.Level p0, net.minecraft.core.BlockPos p1, net.minecraft.world.level.block.state.BlockState p2) { kiln.Missing.called("net.minecraft.world.level.block.Block.spawnDestroyParticles"); }
    public java.util.function.Function<net.minecraft.world.level.block.state.BlockState, net.minecraft.world.phys.shapes.VoxelShape> getShapeForEachState(java.util.function.Function<net.minecraft.world.level.block.state.BlockState, net.minecraft.world.phys.shapes.VoxelShape> p0, net.minecraft.world.level.block.state.properties.Property<?>... p1) { kiln.Missing.called("net.minecraft.world.level.block.Block.getShapeForEachState"); return null; }
    public static record ShapePairKey(net.minecraft.world.phys.shapes.VoxelShape first, net.minecraft.world.phys.shapes.VoxelShape second) {
    }
    public static @interface UpdateFlags {
    }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    protected java.util.function.Function<net.minecraft.world.level.block.state.BlockState, net.minecraft.world.phys.shapes.VoxelShape> getShapeForEachState(java.util.function.Function<net.minecraft.world.level.block.state.BlockState, net.minecraft.world.phys.shapes.VoxelShape> p0) { kiln.Missing.called("net.minecraft.world.level.block.Block.getShapeForEachState"); return null; }
    protected void tryDropExperience(net.minecraft.server.level.ServerLevel p0, net.minecraft.core.BlockPos p1, net.minecraft.world.item.ItemStack p2, net.minecraft.util.valueproviders.IntProvider p3) { kiln.Missing.called("net.minecraft.world.level.block.Block.tryDropExperience"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public boolean hasDynamicShape() { kiln.Missing.called("net.minecraft.world.level.block.Block.hasDynamicShape"); return false; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
