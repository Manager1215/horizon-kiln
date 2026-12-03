package net.minecraft.world.level.block;

/**
 * Kiln's stand-in for redstone dust, by hand for its colours (D-314): {@link #COLORS} is the dust's tint at each power,
 * 0 to 15, dark red to bright red as the game draws it (Polytone copies it as it starts). Its members are the game's
 * names; the wire's logic is Horizon's.
 */
public class RedstoneWireBlock extends net.minecraft.world.level.block.Block {
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.world.level.block.state.properties.RedstoneSide> NORTH = net.minecraft.world.level.block.state.properties.BlockStateProperties.NORTH_REDSTONE;
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.world.level.block.state.properties.RedstoneSide> EAST = net.minecraft.world.level.block.state.properties.BlockStateProperties.EAST_REDSTONE;
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.world.level.block.state.properties.RedstoneSide> SOUTH = net.minecraft.world.level.block.state.properties.BlockStateProperties.SOUTH_REDSTONE;
    public static final net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.world.level.block.state.properties.RedstoneSide> WEST = net.minecraft.world.level.block.state.properties.BlockStateProperties.WEST_REDSTONE;
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty POWER = net.minecraft.world.level.block.state.properties.BlockStateProperties.POWER;
    public static final java.util.Map<net.minecraft.core.Direction, net.minecraft.world.level.block.state.properties.EnumProperty<net.minecraft.world.level.block.state.properties.RedstoneSide>> PROPERTY_BY_DIRECTION = new java.util.HashMap<>();
    public static final int[] COLORS = new int[16];

    static {
        for (int power = 0; power < 16; power++) {
            float f = power / 15.0F;
            float red = f * 0.6F + (f > 0.0F ? 0.4F : 0.3F);
            float green = Math.clamp(f * f * 0.7F - 0.5F, 0.0F, 1.0F);
            float blue = Math.clamp(f * f * 0.6F - 0.7F, 0.0F, 1.0F);
            COLORS[power] = net.minecraft.util.ARGB.colorFromFloat(1.0F, red, green, blue);
        }
    }

    private boolean shouldSignal;
    public RedstoneWireBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties p0) { super(p0); }
    private net.minecraft.world.level.block.state.BlockState getConnectionState(net.minecraft.world.level.BlockGetter p0, net.minecraft.world.level.block.state.BlockState p1, net.minecraft.core.BlockPos p2) { kiln.Missing.called("net.minecraft.world.level.block.RedstoneWireBlock.getConnectionState"); return null; }
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, net.minecraft.world.level.block.state.BlockState> p0) { p0.add(net.minecraft.world.level.block.RedstoneWireBlock.NORTH, net.minecraft.world.level.block.RedstoneWireBlock.EAST, net.minecraft.world.level.block.RedstoneWireBlock.SOUTH, net.minecraft.world.level.block.RedstoneWireBlock.WEST, net.minecraft.world.level.block.RedstoneWireBlock.POWER); }
    protected RedstoneWireBlock() { super((net.minecraft.world.level.block.state.BlockBehaviour.Properties) null); }
}
