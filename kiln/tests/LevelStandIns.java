import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.permission.v1.PermissionContextOwner;
import net.fabricmc.fabric.api.permission.v1.PermissionNode;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.ticks.ScheduledTick;

/**
 * The Level-family stand-ins of D-317, a line each for kiln/tests/level_stand_ins.rs: a mod's fluid declares its
 * states' properties as the game's does and its states are values of them (Resourceful Lib, Architectury, Biomes O'
 * Plenty), a chunk carries attachments (Balm), Fabric's permission checks answer without a provider (WorldEdit),
 * records' other constructors (Lithostitched, Puzzles Lib, Leaves Be Gone) and the members mods name exist. It runs as
 * a source file with kiln-runtime.jar and the libraries on the class path.
 */
public class LevelStandIns {
    /** A mod's flowing fluid, as Resourceful Lib's: a level in its flowing states. */
    static final class ModFluid extends FlowingFluid {
        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public Fluid getFlowing() {
            return this;
        }

        @Override
        public Fluid getSource() {
            return this;
        }
    }

    public static void main(String[] args) throws Exception {
        ModFluid fluid = new ModFluid();
        FluidState state = fluid.defaultFluidState();
        FluidState three = state.setValue(FlowingFluid.LEVEL, 3);
        System.out.println("fluid " + fluid.getStateDefinition().getPossibleStates().size() + " "
                + state.hasProperty(FlowingFluid.LEVEL) + " " + three.getValue(FlowingFluid.LEVEL) + " "
                + (three == state.setValue(FlowingFluid.LEVEL, 3)) + " " + (three.getType() == fluid) + " "
                + fluid.getFlowing(5, true).getValue(FlowingFluid.LEVEL) + " "
                + fluid.getFlowing(5, true).getValue(FlowingFluid.FALLING));
        // Still water, as a water block holds it; the default state is the definition's first, falling (as the game's).
        FluidState water = Fluids.WATER.getSource(false);
        System.out.println("water " + water.isSource() + " " + water.getAmount() + " "
                + water.hasProperty(FlowingFluid.LEVEL) + " " + water.getValue(FlowingFluid.FALLING) + " "
                + Fluids.WATER.defaultFluidState().getValue(FlowingFluid.FALLING) + " "
                + Fluids.EMPTY.defaultFluidState().isEmpty());

        System.out.println("chunk " + AttachmentTarget.class.isAssignableFrom(
                net.minecraft.world.level.chunk.ChunkAccess.class));

        PermissionNode<Boolean> node = PermissionNode.of(Identifier.fromNamespaceAndPath("worldedit", "wand"));
        PermissionContextOwner owner = new PermissionContextOwner() {};
        System.out.println("permission " + node.key() + " " + owner.checkPermission(node) + " "
                + owner.checkPermission(node, true) + " " + owner.checkPermission(node.key(), PermissionLevel.ALL) + " "
                + owner.checkPermission(node.key(), PermissionLevel.GAMEMASTERS) + " "
                + PermissionContextOwner.class.isAssignableFrom(net.minecraft.server.level.ServerPlayer.class));

        InclusiveRange<Integer> one = new InclusiveRange<>(5);
        ScheduledTick<String> tick = new ScheduledTick<>("t", net.minecraft.core.BlockPos.ZERO, 7L, 2L);
        System.out.println("records " + one.minInclusive() + ".." + one.maxInclusive() + " " + tick.triggerTick() + " "
                + tick.subTickOrder());

        net.minecraft.world.item.ItemStack.class.getMethod("getCraftingRemainder");
        net.minecraft.client.gui.components.EditBox.class.getConstructor(net.minecraft.client.gui.Font.class,
                net.minecraft.network.chat.Component.class);
        net.minecraft.server.level.ServerLevel.class.getConstructor(net.minecraft.server.MinecraftServer.class,
                java.util.concurrent.Executor.class,
                net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess.class,
                net.minecraft.world.level.storage.ServerLevelData.class, net.minecraft.resources.ResourceKey.class,
                net.minecraft.world.level.dimension.LevelStem.class, boolean.class, long.class, java.util.List.class,
                boolean.class);
        System.out.println("members true");

        // The game's vertex formats laid out as its builder does (Dynamic Surroundings sizes its buffers by them).
        var particle = com.mojang.blaze3d.vertex.DefaultVertexFormat.PARTICLE;
        System.out.println("vertex " + particle.getVertexSize() + " " + particle.getElement("UV0").offset() + " "
                + particle.getElements().size() + " " + com.mojang.blaze3d.vertex.DefaultVertexFormat.ENTITY.getVertexSize()
                + " " + com.mojang.blaze3d.vertex.DefaultVertexFormat.BLOCK.contains("Normal"));

        // A tag written as #id and read back (Advanced Loot Info's configuration), and the client's level data.
        var codec = net.minecraft.tags.TagKey.hashedCodec(net.minecraft.core.registries.Registries.BLOCK);
        var logs = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
                Identifier.fromNamespaceAndPath("minecraft", "logs"));
        var json = codec.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, logs).getOrThrow();
        System.out.println("tag " + json.getAsString() + " "
                + codec.parse(com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow().equals(logs) + " "
                + new net.minecraft.client.multiplayer.ClientLevel.ClientLevelData(net.minecraft.world.Difficulty.HARD,
                        false, true).isFlat);

        // Every block state numbered once (WorldEdit's state ids): two states, two numbers, each back to its state.
        var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
        var granite = net.minecraft.world.level.block.Blocks.GRANITE.defaultBlockState();
        int a = net.minecraft.world.level.block.Block.getId(stone);
        int b = net.minecraft.world.level.block.Block.getId(granite);
        System.out.println("ids " + (a != b) + " " + (net.minecraft.world.level.block.Block.stateById(a) == stone) + " "
                + (net.minecraft.world.level.block.Block.stateById(b) == granite));
    }
}
