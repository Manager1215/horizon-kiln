package net.minecraft.world.level.block;

/**
 * Kiln's stand-in for {@code GrowingPlantHeadBlock} (kelp, cave vines, a mod's vines): the head's {@code age} state, which
 * the mods' own heads set at start (Enderscape's blinklight vines, D-272). Growth is not Kiln's: the rest names only.
 */

public abstract class GrowingPlantHeadBlock extends net.minecraft.world.level.block.GrowingPlantBlock implements net.minecraft.world.level.block.BonemealableBlock {
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty AGE = net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_25;
    protected GrowingPlantHeadBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties p0, net.minecraft.core.Direction p1, net.minecraft.world.phys.shapes.VoxelShape p2, boolean p3, double p4) { super(p0, p1, p2, p3); }
    public net.minecraft.world.level.block.state.BlockState getStateForPlacement(net.minecraft.util.RandomSource p0) { kiln.Missing.called("net.minecraft.world.level.block.GrowingPlantHeadBlock.getStateForPlacement"); return null; }
    protected void randomTick(net.minecraft.world.level.block.state.BlockState p0, net.minecraft.server.level.ServerLevel p1, net.minecraft.core.BlockPos p2, net.minecraft.util.RandomSource p3) { kiln.Missing.called("net.minecraft.world.level.block.GrowingPlantHeadBlock.randomTick"); }
    protected net.minecraft.world.level.block.state.BlockState getGrowIntoState(net.minecraft.world.level.block.state.BlockState p0, net.minecraft.util.RandomSource p1) { kiln.Missing.called("net.minecraft.world.level.block.GrowingPlantHeadBlock.getGrowIntoState"); return null; }
    public boolean isMaxAge(net.minecraft.world.level.block.state.BlockState p0) { kiln.Missing.called("net.minecraft.world.level.block.GrowingPlantHeadBlock.isMaxAge"); return false; }
    protected net.minecraft.world.level.block.state.BlockState updateShape(net.minecraft.world.level.block.state.BlockState p0, net.minecraft.world.level.LevelReader p1, net.minecraft.world.level.ScheduledTickAccess p2, net.minecraft.core.BlockPos p3, net.minecraft.core.Direction p4, net.minecraft.core.BlockPos p5, net.minecraft.world.level.block.state.BlockState p6, net.minecraft.util.RandomSource p7) { kiln.Missing.called("net.minecraft.world.level.block.GrowingPlantHeadBlock.updateShape"); return null; }
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, net.minecraft.world.level.block.state.BlockState> p0) { p0.add(AGE); }
    public boolean isValidBonemealTarget(net.minecraft.world.level.LevelReader p0, net.minecraft.core.BlockPos p1, net.minecraft.world.level.block.state.BlockState p2, net.minecraft.world.level.block.BonemealSource p3) { kiln.Missing.called("net.minecraft.world.level.block.GrowingPlantHeadBlock.isValidBonemealTarget"); return false; }
    public boolean isBonemealSuccess(net.minecraft.world.level.Level p0, net.minecraft.util.RandomSource p1, net.minecraft.core.BlockPos p2, net.minecraft.world.level.block.state.BlockState p3, net.minecraft.world.level.block.BonemealSource p4) { kiln.Missing.called("net.minecraft.world.level.block.GrowingPlantHeadBlock.isBonemealSuccess"); return false; }
    public void performBonemeal(net.minecraft.server.level.ServerLevel p0, net.minecraft.util.RandomSource p1, net.minecraft.core.BlockPos p2, net.minecraft.world.level.block.state.BlockState p3, net.minecraft.world.level.block.BonemealSource p4) { kiln.Missing.called("net.minecraft.world.level.block.GrowingPlantHeadBlock.performBonemeal"); }
    protected net.minecraft.world.level.block.GrowingPlantHeadBlock getHeadBlock() { kiln.Missing.called("net.minecraft.world.level.block.GrowingPlantHeadBlock.getHeadBlock"); return this; }
    protected GrowingPlantHeadBlock() { super(); }
}
