package net.minecraft.world.entity;

/**
 * Kiln's stand-in for {@code Mob} (written by hand from the generated one, D-296): Horizon runs the mobs, so most bodies
 * say they are missing. By hand: what Let Me Despawn's mixin needs, the mob's persistence and the looting methods it
 * goes into ({@code equipItemIfPossible}, {@code setItemSlotAndDropWhenKilled}, {@code checkDespawn}).
 */
public abstract class Mob extends net.minecraft.world.entity.LivingEntity implements net.minecraft.world.entity.Targeting, net.minecraft.world.entity.EquipmentUser, net.minecraft.world.entity.Leashable {
    public static final java.util.List<net.minecraft.world.entity.EquipmentSlot> EQUIPMENT_POPULATION_ORDER = new java.util.ArrayList<>();
    public int ambientSoundTime;
    public int xpReward;
    protected net.minecraft.world.entity.ai.control.LookControl lookControl;
    protected net.minecraft.world.entity.ai.control.MoveControl moveControl;
    protected net.minecraft.world.entity.ai.control.JumpControl jumpControl;
    protected net.minecraft.world.entity.ai.navigation.PathNavigation navigation;
    public net.minecraft.world.entity.ai.goal.GoalSelector goalSelector;
    public net.minecraft.world.entity.ai.goal.GoalSelector targetSelector;
    private boolean persistenceRequired;
    public java.util.Optional<net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable>> lootTable;
    protected Mob(net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob> p0, net.minecraft.world.level.Level p1) { super(p0, p1); }
    protected void registerGoals() { kiln.Missing.called("net.minecraft.world.entity.Mob.registerGoals"); }
    public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createMobAttributes() { kiln.Missing.called("net.minecraft.world.entity.Mob.createMobAttributes"); return new net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder(); }
    protected net.minecraft.world.entity.ai.navigation.PathNavigation createNavigation(net.minecraft.world.level.Level p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.createNavigation"); return null; }
    public float getPathfindingMalus(net.minecraft.world.level.pathfinder.PathType p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.getPathfindingMalus"); return 0.0F; }
    public void setPathfindingMalus(net.minecraft.world.level.pathfinder.PathType p0, float p1) { kiln.Missing.called("net.minecraft.world.entity.Mob.setPathfindingMalus"); }
    public net.minecraft.world.entity.ai.control.LookControl getLookControl() { kiln.Missing.called("net.minecraft.world.entity.Mob.getLookControl"); return null; }
    public net.minecraft.world.entity.ai.control.MoveControl getMoveControl() { kiln.Missing.called("net.minecraft.world.entity.Mob.getMoveControl"); return null; }
    public net.minecraft.world.entity.ai.control.JumpControl getJumpControl() { kiln.Missing.called("net.minecraft.world.entity.Mob.getJumpControl"); return null; }
    public net.minecraft.world.entity.ai.navigation.PathNavigation getNavigation() { kiln.Missing.called("net.minecraft.world.entity.Mob.getNavigation"); return null; }
    public net.minecraft.world.entity.LivingEntity getControllingPassenger() { kiln.Missing.called("net.minecraft.world.entity.Mob.getControllingPassenger"); return null; }
    public net.minecraft.world.entity.ai.sensing.Sensing getSensing() { kiln.Missing.called("net.minecraft.world.entity.Mob.getSensing"); return null; }
    public net.minecraft.world.entity.LivingEntity getTarget() { kiln.Missing.called("net.minecraft.world.entity.Mob.getTarget"); return null; }
    public net.minecraft.world.entity.LivingEntity getTargetUnchecked() { kiln.Missing.called("net.minecraft.world.entity.Mob.getTargetUnchecked"); return null; }
    protected net.minecraft.world.entity.LivingEntity getTargetFromBrain() { kiln.Missing.called("net.minecraft.world.entity.Mob.getTargetFromBrain"); return null; }
    public void setTarget(net.minecraft.world.entity.LivingEntity p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.setTarget"); }
    public boolean canAttack(net.minecraft.world.entity.LivingEntity p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.canAttack"); return false; }
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.defineSynchedData"); }
    public int getAmbientSoundInterval() { kiln.Missing.called("net.minecraft.world.entity.Mob.getAmbientSoundInterval"); return 0; }
    public void playAmbientSound() { kiln.Missing.called("net.minecraft.world.entity.Mob.playAmbientSound"); }
    public void baseTick() { kiln.Missing.called("net.minecraft.world.entity.Mob.baseTick"); }
    public void spawnAnim() { kiln.Missing.called("net.minecraft.world.entity.Mob.spawnAnim"); }
    public void handleEntityEvent(byte p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.handleEntityEvent"); }
    public void tick() { kiln.Missing.called("net.minecraft.world.entity.Mob.tick"); }
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.addAdditionalSaveData"); }
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.readAdditionalSaveData"); }
    /** The game's: its type's table (D-341). */
    public java.util.Optional<net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable>> getLootTable() {
        return getType().getDefaultLootTable();
    }
    public long getLootTableSeed() { kiln.Missing.called("net.minecraft.world.entity.Mob.getLootTableSeed"); return 0L; }
    public void setZza(float p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.setZza"); }
    public void setYya(float p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.setYya"); }
    public void setXxa(float p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.setXxa"); }
    public void setSpeed(float p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.setSpeed"); }
    public void aiStep() { kiln.Missing.called("net.minecraft.world.entity.Mob.aiStep"); }
    protected void pickUpItem(net.minecraft.server.level.ServerLevel p0, net.minecraft.world.entity.item.ItemEntity p1) { kiln.Missing.called("net.minecraft.world.entity.Mob.pickUpItem"); }
    public void setGuaranteedDrop(net.minecraft.world.entity.EquipmentSlot p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.setGuaranteedDrop"); }
    public boolean canHoldItem(net.minecraft.world.item.ItemStack p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.canHoldItem"); return false; }
    public boolean wantsToPickUp(net.minecraft.server.level.ServerLevel p0, net.minecraft.world.item.ItemStack p1) { kiln.Missing.called("net.minecraft.world.entity.Mob.wantsToPickUp"); return false; }
    public boolean requiresCustomPersistence() { kiln.Missing.called("net.minecraft.world.entity.Mob.requiresCustomPersistence"); return false; }

    /** Kiln's own: why Horizon despawns the mob, as {@link #checkDespawn} tells it (0 none: Horizon decides alone). */
    protected int kiln$despawn;

    /**
     * The game's despawn check, with its three ways out ({@code discard}: the peaceful difficulty, too far from every
     * player, idle at a middle distance), the shape mods' mixins name by ordinal (Let Me Despawn's at the second and
     * third). Horizon checks the despawn itself ({@code check_despawn}, with no hook): here the way out is the one
     * {@link #kiln$despawn} says, none unless a bridge row set it.
     */
    public void checkDespawn() {
        if (kiln$despawn == 1) {
            discard();
        } else if (!isPersistenceRequired() && !requiresCustomPersistence()) {
            if (kiln$despawn == 2) {
                discard();
            }
            if (kiln$despawn == 3) {
                discard();
            }
        }
    }

    /**
     * The game's pickup: the mob wears or holds what it picked up, and stays (persistent). On Kiln's Mixin bridge
     * (D-296, the {@code mob_pickup} row at horizon-gaps' {@code mob-persistence}) Horizon's looting loop already did
     * it: the body makes the mob persistent as the game's does and gives back the stack it took, so mixins at its
     * return (Let Me Despawn's) see the pickup done. A mod's own call does nothing in Horizon's world.
     */
    public net.minecraft.world.item.ItemStack equipItemIfPossible(net.minecraft.server.level.ServerLevel level,
            net.minecraft.world.item.ItemStack stack) {
        if (kiln.Bridge.calling("equipItemIfPossible")) {
            persistenceRequired = true;
            return kiln.Bridge.body(stack, level, stack);
        }
        kiln.Missing.called("net.minecraft.world.entity.Mob.equipItemIfPossible");
        return net.minecraft.world.item.ItemStack.EMPTY;
    }

    /** The game's: the item goes into the slot, drops when the mob is killed, and the mob stays (persistent). */
    public void setItemSlotAndDropWhenKilled(net.minecraft.world.entity.EquipmentSlot slot,
            net.minecraft.world.item.ItemStack stack) {
        setItemSlot(slot, stack);
        persistenceRequired = true;
    }

    /** Kiln's own: whether the mob is persistent after the call (the bridge's out, D-296). */
    public boolean kiln$persistent() {
        return persistenceRequired;
    }

    /** Kiln's own: the mob's persistence as Horizon has it, before the call. */
    public Mob kiln$persistent(boolean persistent) {
        persistenceRequired = persistent;
        return this;
    }
    protected void customServerAiStep(net.minecraft.server.level.ServerLevel p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.customServerAiStep"); }
    public int getMaxHeadXRot() { kiln.Missing.called("net.minecraft.world.entity.Mob.getMaxHeadXRot"); return 0; }
    public int getMaxHeadYRot() { kiln.Missing.called("net.minecraft.world.entity.Mob.getMaxHeadYRot"); return 0; }
    public void lookAt(net.minecraft.world.entity.Entity p0, float p1, float p2) { kiln.Missing.called("net.minecraft.world.entity.Mob.lookAt"); }
    public static boolean checkMobSpawnRules(net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob> p0, net.minecraft.world.level.LevelAccessor p1, net.minecraft.world.entity.EntitySpawnReason p2, net.minecraft.core.BlockPos p3, net.minecraft.util.RandomSource p4) { kiln.Missing.called("net.minecraft.world.entity.Mob.checkMobSpawnRules"); return false; }
    public boolean checkSpawnRules(net.minecraft.world.level.LevelAccessor p0, net.minecraft.world.entity.EntitySpawnReason p1) { kiln.Missing.called("net.minecraft.world.entity.Mob.checkSpawnRules"); return false; }
    public boolean checkSpawnObstruction(net.minecraft.world.level.LevelReader p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.checkSpawnObstruction"); return false; }
    public int getMaxSpawnClusterSize() { kiln.Missing.called("net.minecraft.world.entity.Mob.getMaxSpawnClusterSize"); return 0; }
    public net.minecraft.world.item.ItemStack getBodyArmorItem() { kiln.Missing.called("net.minecraft.world.entity.Mob.getBodyArmorItem"); return null; }
    public boolean isSaddled() { kiln.Missing.called("net.minecraft.world.entity.Mob.isSaddled"); return false; }
    public boolean isWearingBodyArmor() { kiln.Missing.called("net.minecraft.world.entity.Mob.isWearingBodyArmor"); return false; }
    protected void dropCustomDeathLoot(net.minecraft.server.level.ServerLevel p0, net.minecraft.world.damagesource.DamageSource p1, boolean p2) { kiln.Missing.called("net.minecraft.world.entity.Mob.dropCustomDeathLoot"); }
    public net.minecraft.world.entity.DropChances getDropChances() { kiln.Missing.called("net.minecraft.world.entity.Mob.getDropChances"); return new net.minecraft.world.entity.DropChances((java.util.Map) null); }
    protected void populateDefaultEquipmentEnchantments(net.minecraft.world.level.ServerLevelAccessor p0, net.minecraft.util.RandomSource p1, net.minecraft.world.DifficultyInstance p2) { kiln.Missing.called("net.minecraft.world.entity.Mob.populateDefaultEquipmentEnchantments"); }
    public net.minecraft.world.entity.SpawnGroupData finalizeSpawn(net.minecraft.world.level.ServerLevelAccessor p0, net.minecraft.world.DifficultyInstance p1, net.minecraft.world.entity.EntitySpawnReason p2, net.minecraft.world.entity.SpawnGroupData p3) { kiln.Missing.called("net.minecraft.world.entity.Mob.finalizeSpawn"); return null; }
    /** The game's: the mob no longer despawns. Kiln's copy of the flag; Horizon's is its own. */
    public void setPersistenceRequired() {
        persistenceRequired = true;
    }
    public void setDropChance(net.minecraft.world.entity.EquipmentSlot p0, float p1) { kiln.Missing.called("net.minecraft.world.entity.Mob.setDropChance"); }
    public boolean canPickUpLoot() { kiln.Missing.called("net.minecraft.world.entity.Mob.canPickUpLoot"); return false; }
    public void setCanPickUpLoot(boolean p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.setCanPickUpLoot"); }
    protected boolean canDispenserEquipIntoSlot(net.minecraft.world.entity.EquipmentSlot p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.canDispenserEquipIntoSlot"); return false; }
    public boolean isPersistenceRequired() {
        return persistenceRequired;
    }
    public net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player p0, net.minecraft.world.InteractionHand p1, net.minecraft.world.phys.Vec3 p2) { kiln.Missing.called("net.minecraft.world.entity.Mob.interact"); return null; }
    protected net.minecraft.world.InteractionResult mobInteract(net.minecraft.world.entity.player.Player p0, net.minecraft.world.InteractionHand p1) { kiln.Missing.called("net.minecraft.world.entity.Mob.mobInteract"); return null; }
    protected void usePlayerItem(net.minecraft.world.entity.player.Player p0, net.minecraft.world.InteractionHand p1, net.minecraft.world.item.ItemStack p2) { kiln.Missing.called("net.minecraft.world.entity.Mob.usePlayerItem"); }
    public boolean isWithinHome(net.minecraft.core.BlockPos p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.isWithinHome"); return false; }
    public void setHomeTo(net.minecraft.core.BlockPos p0, int p1) { kiln.Missing.called("net.minecraft.world.entity.Mob.setHomeTo"); }
    public net.minecraft.core.BlockPos getHomePosition() { kiln.Missing.called("net.minecraft.world.entity.Mob.getHomePosition"); return null; }
    public int getHomeRadius() { kiln.Missing.called("net.minecraft.world.entity.Mob.getHomeRadius"); return 0; }
    public void clearHome() { kiln.Missing.called("net.minecraft.world.entity.Mob.clearHome"); }
    public boolean hasHome() { kiln.Missing.called("net.minecraft.world.entity.Mob.hasHome"); return false; }
    public net.minecraft.world.entity.Leashable.LeashData getLeashData() { kiln.Missing.called("net.minecraft.world.entity.Mob.getLeashData"); return null; }
    public void setLeashData(net.minecraft.world.entity.Leashable.LeashData p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.setLeashData"); }
    public boolean canBeLeashed() { kiln.Missing.called("net.minecraft.world.entity.Mob.canBeLeashed"); return false; }
    public boolean isEffectiveAi() { kiln.Missing.called("net.minecraft.world.entity.Mob.isEffectiveAi"); return false; }
    public void setNoAi(boolean p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.setNoAi"); }
    public void setLeftHanded(boolean p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.setLeftHanded"); }
    public void setAggressive(boolean p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.setAggressive"); }
    public boolean isNoAi() { kiln.Missing.called("net.minecraft.world.entity.Mob.isNoAi"); return false; }
    public boolean isLeftHanded() { kiln.Missing.called("net.minecraft.world.entity.Mob.isLeftHanded"); return false; }
    public boolean isAggressive() { kiln.Missing.called("net.minecraft.world.entity.Mob.isAggressive"); return false; }
    public void setBaby(boolean p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.setBaby"); }
    public net.minecraft.world.entity.HumanoidArm getMainArm() { kiln.Missing.called("net.minecraft.world.entity.Mob.getMainArm"); return null; }
    public boolean isWithinMeleeAttackRange(net.minecraft.world.entity.LivingEntity p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.isWithinMeleeAttackRange"); return false; }
    protected net.minecraft.world.phys.AABB getAttackBoundingBox(double p0) { kiln.Missing.called("net.minecraft.world.entity.Mob.getAttackBoundingBox"); return null; }
    public boolean doHurtTarget(net.minecraft.server.level.ServerLevel p0, net.minecraft.world.entity.Entity p1) { kiln.Missing.called("net.minecraft.world.entity.Mob.doHurtTarget"); return false; }
    public net.minecraft.world.entity.ai.goal.GoalSelector getGoalSelector() { kiln.Missing.called("net.minecraft.world.entity.Mob.getGoalSelector"); return null; }
    public net.minecraft.world.item.ItemStack getPickResult() { kiln.Missing.called("net.minecraft.world.entity.Mob.getPickResult"); return null; }
    public void swing(net.minecraft.world.InteractionHand p0, net.minecraft.world.item.component.SwingAnimation p1) { kiln.Missing.called("net.minecraft.world.entity.Mob.swing"); }
    protected Mob() { super(); }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
