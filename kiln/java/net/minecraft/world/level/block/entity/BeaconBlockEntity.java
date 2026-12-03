// Kiln's stand-in (D-282): the beacon's effects by tier as the game has them (Friends & Foes adds one to the first tier
// at start); the rest as generated.

package net.minecraft.world.level.block.entity;

public class BeaconBlockEntity extends net.minecraft.world.level.block.entity.BlockEntity implements net.minecraft.world.MenuProvider, net.minecraft.world.Nameable, net.minecraft.world.level.block.entity.BeaconBeamOwner {
    public static final java.util.List<java.util.List<net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>>> BEACON_EFFECTS = java.util.List.of(
        java.util.List.of(net.minecraft.world.effect.MobEffects.SPEED, net.minecraft.world.effect.MobEffects.HASTE),
        java.util.List.of(net.minecraft.world.effect.MobEffects.RESISTANCE, net.minecraft.world.effect.MobEffects.JUMP_BOOST),
        java.util.List.of(net.minecraft.world.effect.MobEffects.STRENGTH),
        java.util.List.of(net.minecraft.world.effect.MobEffects.REGENERATION));
    public static final java.util.Set<net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>> VALID_EFFECTS = BEACON_EFFECTS.stream()
        .flatMap(java.util.Collection::stream).collect(java.util.stream.Collectors.toSet());
    public int levels;
    public BeaconBlockEntity(net.minecraft.core.BlockPos p0, net.minecraft.world.level.block.state.BlockState p1) { super((net.minecraft.world.level.block.entity.BlockEntityType) null, p0, p1); }
    public java.util.List<net.minecraft.world.level.block.entity.BeaconBeamOwner.Section> getBeamSections() { kiln.Missing.called("net.minecraft.world.level.block.entity.BeaconBlockEntity.getBeamSections"); return new java.util.ArrayList<>(); }
    public net.minecraft.world.inventory.AbstractContainerMenu createMenu(int p0, net.minecraft.world.entity.player.Inventory p1, net.minecraft.world.entity.player.Player p2) { kiln.Missing.called("net.minecraft.world.level.block.entity.BeaconBlockEntity.createMenu"); return null; }
    public net.minecraft.network.chat.Component getDisplayName() { kiln.Missing.called("net.minecraft.world.level.block.entity.BeaconBlockEntity.getDisplayName"); return null; }
    public net.minecraft.network.chat.Component getName() { kiln.Missing.called("net.minecraft.world.level.block.entity.BeaconBlockEntity.getName"); return null; }
    protected BeaconBlockEntity() { super((net.minecraft.world.level.block.entity.BlockEntityType) null, (net.minecraft.core.BlockPos) null, (net.minecraft.world.level.block.state.BlockState) null); }
}
