package net.minecraft.world.entity;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;

/** Kiln's stand-in for {@code LivingEntity}: health, attributes and what the entity holds. */
public abstract class LivingEntity extends Entity implements Attackable {
    protected float health = 20.0F;

    public LivingEntity() {}

    public LivingEntity(EntityType<? extends LivingEntity> type, net.minecraft.world.level.Level level) {
        super(type, level);
    }
    protected final Map<Holder<Attribute>, AttributeInstance> attributes = new HashMap<>();
    protected ItemStack mainHand = ItemStack.EMPTY;
    protected ItemStack offHand = ItemStack.EMPTY;
    /** What it wears (armour, a body slot), by slot; the hands are above. */
    protected final Map<EquipmentSlot, ItemStack> worn = new java.util.EnumMap<>(EquipmentSlot.class);
    /** Its effects, by effect, as the game said. */
    protected final Map<Holder<net.minecraft.world.effect.MobEffect>, net.minecraft.world.effect.MobEffectInstance>
            activeEffects = new java.util.LinkedHashMap<>();

    /** Ticks after a mod's impulse (a launch) when a fall doesn't hurt: kept in Java; Horizon's fall damage is its own. */
    protected int postImpulseGraceTime;

    public void applyPostImpulseGraceTime(int ticks) {
        postImpulseGraceTime = Math.max(postImpulseGraceTime, ticks);
    }

    /**
     * A living entity's tick: {@link Entity#tick}'s, for the window's player (D-093), the server's players, and the
     * server's other living entities as Horizon ticks them (Kiln's Mixin bridge's {@code entity_tick} row, D-145).
     */
    @Override
    public void tick() {
        kiln.Bridge.body(null);
        super.tick();
        // As vanilla's: the entity's movement and AI step in its tick (D-200), Horizon's own; the mods' mixins in it run.
        aiStep();
    }

    /** The entity's movement and AI, in its tick: Horizon moves it, so the body is empty. */
    public void aiStep() {}

    /**
     * A jump off the ground: Horizon jumps the entity, so its body is the bridge's ({@code living_jump}, D-200). When a
     * mod calls it, nothing moves.
     */
    protected void jumpFromGround() {
        if (kiln.Bridge.calling("jumpFromGround")) {
            kiln.Bridge.body(null);
        }
    }

    /**
     * A fall's damage, as the entity lands: Horizon deals it, so the body is the bridge's ({@code living_fall}, D-200):
     * the distance and multiplier as the mods' mixins left them go back. When a mod calls it, nothing is dealt.
     */
    public boolean causeFallDamage(double fallDistance, float damageMultiplier,
            net.minecraft.world.damagesource.DamageSource damageSource) {
        if (kiln.Bridge.calling("causeFallDamage")) {
            kiln.Bridge.body(null, fallDistance, damageMultiplier, damageSource);
        }
        return false;
    }

    public java.util.Collection<net.minecraft.world.effect.MobEffectInstance> getActiveEffects() {
        return activeEffects.values();
    }

    public Map<Holder<net.minecraft.world.effect.MobEffect>, net.minecraft.world.effect.MobEffectInstance> getActiveEffectsMap() {
        return activeEffects;
    }

    public boolean hasEffect(Holder<net.minecraft.world.effect.MobEffect> effect) {
        return getEffect(effect) != null;
    }

    public net.minecraft.world.effect.MobEffectInstance getEffect(Holder<net.minecraft.world.effect.MobEffect> effect) {
        net.minecraft.world.effect.MobEffectInstance found = activeEffects.get(effect);
        if (found == null) {
            for (net.minecraft.world.effect.MobEffectInstance e : activeEffects.values()) {
                if (e.is(effect)) {
                    return e;
                }
            }
        }
        return found;
    }

    /** Whether all {@code effects} are ambient (a beacon's), as vanilla's particles ask. */
    public static boolean areAllEffectsAmbient(java.util.Collection<net.minecraft.world.effect.MobEffectInstance> effects) {
        for (net.minecraft.world.effect.MobEffectInstance e : effects) {
            if (e.isVisible() && !e.isAmbient()) {
                return false;
            }
        }
        return true;
    }

    /** Its scale attribute: Kiln keeps none, so its size is its type's (D-173). */
    public float getScale() {
        return 1.0F;
    }

    public float getHealth() {
        return health;
    }

    private net.minecraft.world.damagesource.CombatTracker combatTracker;

    /** What hurt it lately, for its death message (on the client, as the game's there: none, D-218). */
    public net.minecraft.world.damagesource.CombatTracker getCombatTracker() {
        if (combatTracker == null) {
            combatTracker = new net.minecraft.world.damagesource.CombatTracker(this);
        }
        return combatTracker;
    }

    /** Dead or dying: no health left, as the game's (DeathLogPlus watches the player's, D-218). */
    public boolean isDeadOrDying() {
        return getHealth() <= 0.0F;
    }

    /** Alive while not removed and with health left, as the game's. */
    @Override
    public boolean isAlive() {
        return !isRemoved() && getHealth() > 0.0F;
    }

    public void setHealth(float health) {
        float clamped = Math.max(0.0F, Math.min(health, getMaxHealth()));
        if (clamped != this.health) {
            this.health = clamped;
            kiln$effect("health " + clamped);
        }
    }

    /**
     * Kiln's own: the health and maximum health the game says a client's mob has (D-321), set without telling the game
     * back (no effect, no attribute change sent).
     */
    public void kiln$health(float health, float max) {
        if (max > 0.0F && getAttribute(Attributes.MAX_HEALTH).getBaseValue() != max) {
            attributes.put(Attributes.MAX_HEALTH, new AttributeInstance(Attributes.MAX_HEALTH, max, max, i -> {}));
        }
        this.health = Math.max(0.0F, health);
    }

    public void heal(float amount) {
        if (kiln.Bridge.calling("heal")) {
            // Horizon's heal ({@code living_heal}, D-200): the amount as the mods' mixins left it goes back, Horizon heals.
            kiln.Bridge.body(null, amount);
            return;
        }
        if (health > 0.0F) {
            setHealth(health + amount);
        }
    }

    public final float getMaxHealth() {
        return (float) getAttributeValue(Attributes.MAX_HEALTH);
    }

    /** The entity's instance of {@code attribute}: as the game said, else at the attribute's default. */
    public AttributeInstance getAttribute(Holder<Attribute> attribute) {
        return attributes.computeIfAbsent(attribute, a -> kiln$newAttribute(a, a.value().getDefaultValue(), a.value().getDefaultValue()));
    }

    private net.minecraft.world.entity.ai.attributes.AttributeMap kiln$attributeMap;

    /** Its attributes as a map: a view of {@link #getAttribute} (D-321). */
    public net.minecraft.world.entity.ai.attributes.AttributeMap getAttributes() {
        if (kiln$attributeMap == null) {
            kiln$attributeMap = net.minecraft.world.entity.ai.attributes.AttributeMap.kiln$of(this);
        }
        return kiln$attributeMap;
    }

    public double getAttributeValue(Holder<Attribute> attribute) {
        return getAttribute(attribute).getValue();
    }

    public double getAttributeBaseValue(Holder<Attribute> attribute) {
        return getAttribute(attribute).getBaseValue();
    }

    public ItemStack getItemInHand(InteractionHand hand) {
        return hand == InteractionHand.MAIN_HAND ? mainHand : offHand;
    }

    /** Swings the arm: Horizon swings the player's when a use takes the click; nothing more here. */
    public boolean swing(InteractionHand hand, net.minecraft.world.item.component.SwingAnimation animation,
            boolean updateSelf) {
        return true;
    }

    public void swing(InteractionHand hand) {
        swing(hand, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
    }

    public void swing(InteractionHand hand, boolean updateSelf) {
        swing(hand, net.minecraft.world.item.component.SwingAnimation.DEFAULT, updateSelf);
    }

    public void setItemInHand(InteractionHand hand, ItemStack stack) {
        if (hand == InteractionHand.MAIN_HAND) {
            mainHand = stack;
        } else {
            offHand = stack;
        }
    }

    /** A living entity is picked by the crosshair while it is in the level, as the game's (D-321). */
    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    public ItemStack getMainHandItem() {
        return mainHand;
    }

    public ItemStack getOffhandItem() {
        return offHand;
    }

    /** Armour points, as the game said for the window's player (its worn armour's own); 0 otherwise. */
    protected double armorValue;

    public int getArmorValue() {
        return (int) Math.floor(armorValue);
    }

    /** Gliding with an elytra, as the game said for the window's player; false otherwise. */
    protected boolean fallFlying;

    public boolean isFallFlying() {
        return fallFlying;
    }

    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return switch (slot) {
            case MAINHAND -> mainHand;
            case OFFHAND -> offHand;
            default -> worn.getOrDefault(slot, ItemStack.EMPTY);
        };
    }

    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
        switch (slot) {
            case MAINHAND -> mainHand = stack;
            case OFFHAND -> offHand = stack;
            default -> worn.put(slot, stack);
        }
    }

    /**
     * The effect taken off, as milk or a mod takes one: whether it had it. The window's player's goes to Horizon
     * ({@code LocalPlayer}); another entity's stays in Java for now.
     */
    public boolean removeEffect(Holder<net.minecraft.world.effect.MobEffect> effect) {
        boolean had = activeEffects.remove(effect) != null;
        if (had) {
            kiln.Missing.called("an effect taken off an entity on the server");
        }
        return had;
    }

    /**
     * The effect given, as the game's {@code addEffect}: taken when the entity hasn't got it, or when it is stronger, or
     * as strong and longer (the game's {@code MobEffectInstance.update}); whether it was taken. A weaker but longer one
     * is taken too, as the game keeps it hidden under the stronger one for when that ends: here the stronger one stays.
     * The server's player hands what it takes to the game ({@link net.minecraft.server.level.ServerPlayer}), whose own
     * rules keep the hidden one; another entity's stays in Java for now.
     */
    public boolean addEffect(net.minecraft.world.effect.MobEffectInstance effect) {
        return addEffect(effect, null);
    }

    public boolean addEffect(net.minecraft.world.effect.MobEffectInstance effect, Entity source) {
        if (effect == null || effect.getEffect() == null) {
            return false;
        }
        net.minecraft.world.effect.MobEffectInstance had = activeEffects.get(effect.getEffect());
        if (had != null && !kiln$stronger(effect, had)) {
            if (!kiln$longer(effect, had)) {
                return false;
            }
            kiln$effectGiven(effect);
            return true;
        }
        activeEffects.put(effect.getEffect(), new net.minecraft.world.effect.MobEffectInstance(effect));
        kiln$effectGiven(effect);
        return true;
    }

    /**
     * The game's {@code forceAddEffect}: {@code newEffect} put in whatever this entity had of it ({@code previousEffect},
     * the game's local, which Status Effect Bars reads at the end, D-304), then given as {@link #addEffect} gives it.
     */
    public void forceAddEffect(net.minecraft.world.effect.MobEffectInstance newEffect, Entity source) {
        if (newEffect == null || newEffect.getEffect() == null) {
            return;
        }
        net.minecraft.world.effect.MobEffectInstance previousEffect = activeEffects.put(newEffect.getEffect(), newEffect);
        if (previousEffect != newEffect) {
            kiln$effectGiven(newEffect);
        }
    }

    /** Whether {@code effect} replaces {@code had}: a higher amplifier, or the same one for longer. */
    private static boolean kiln$stronger(net.minecraft.world.effect.MobEffectInstance effect,
            net.minecraft.world.effect.MobEffectInstance had) {
        if (effect.getAmplifier() != had.getAmplifier()) {
            return effect.getAmplifier() > had.getAmplifier();
        }
        return kiln$longer(effect, had);
    }

    /** Whether {@code effect} lasts longer than {@code had}. */
    private static boolean kiln$longer(net.minecraft.world.effect.MobEffectInstance effect,
            net.minecraft.world.effect.MobEffectInstance had) {
        return !had.isInfiniteDuration() && (effect.isInfiniteDuration() || effect.getDuration() > had.getDuration());
    }

    /** Kiln's own: an effect this entity took ({@link #addEffect}), for the game to give it. */
    protected void kiln$effectGiven(net.minecraft.world.effect.MobEffectInstance effect) {
        kiln.Missing.called("an effect given to an entity on the server");
    }

    /** Kiln's own: an instance of {@code attribute} whose new base becomes an effect. */
    protected AttributeInstance kiln$newAttribute(Holder<Attribute> attribute, double base, double value) {
        return new AttributeInstance(attribute, base, value, i -> i.getAttribute().unwrapKey()
                .ifPresent(k -> kiln$effect("attribute " + k.identifier() + " " + i.getBaseValue())));
    }

    /**
     * Taking an item or orb from the ground: the pickup animation, which Horizon plays. Nothing here; the pickup
     * stand-ins call it where vanilla's {@code playerTouch} does, so a mixin at it finds its place (D-213).
     */
    public void take(net.minecraft.world.entity.Entity entity, int count) {
        // As the game's: a server player's take of an item goes to the client as the take-item packet, whose handler
        // the mods' client mixins hook (Iceberg's new-item event, D-339); the client gets a copy of the item.
        if (this instanceof net.minecraft.server.level.ServerPlayer
                && entity instanceof net.minecraft.world.entity.item.ItemEntity item && !item.getItem().isEmpty()) {
            net.minecraft.world.entity.item.ItemEntity copy = item.kiln$copyForClient();
            net.minecraft.client.multiplayer.ClientPacketListener.kiln$take(copy, getId(), count);
        }
    }

    /** An item was picked up: Horizon's (the advancement trigger, the item's thrower). Nothing here (D-213). */
    public void onItemPickup(net.minecraft.world.entity.item.ItemEntity item) {
    }

    /** The head's yaw; the window's player's is its yaw, as the game turns its head with the camera. */
    @Override
    public float getYHeadRot() {
        return yHeadRot;
    }

    /**
     * The experience it drops when {@code killer} kills it, as the game's: its base reward (D-243). Horizon drops the
     * game's own orbs; a mod reads it to drop more (easeon-ss-xpbooster).
     */
    public final int getExperienceReward(net.minecraft.server.level.ServerLevel level,
            net.minecraft.world.entity.Entity killer) {
        return getBaseExperienceReward(level);
    }

    /** The game's: the experience it drops; none here, a mob of the game's (kiln.Bridge) says its own (D-243). */
    protected int getBaseExperienceReward(net.minecraft.server.level.ServerLevel level) {
        return 0;
    }

    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    /**
     * The entity died on the server, of {@code source}: Horizon kills it; the mods' mixins in this run at Horizon's
     * {@code mob_killed} hook for a mob a player killed (Kiln's Mixin bridge, D-106).
     */
    public void die(net.minecraft.world.damagesource.DamageSource source) {
        kiln.Bridge.body(null, source);
    }

    /**
     * The entity hurt by {@code amount} on the server: Horizon hurts it; the mods' mixins in this run at Horizon's
     * {@code living_incoming_damage} hook, where a mixin that cancels it at its head cancels the hit and one that
     * changes the amount changes the damage (Kiln's Mixin bridge, D-102). Hurt: true, as the game's when it is.
     */
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        boolean hurt = kiln.Bridge.body(Boolean.TRUE, level, source, amount);
        if (amount > 0.0F) {
            actuallyHurt(level, source, amount);
        }
        return hurt;
    }

    /**
     * Kiln's own, at Horizon's {@code living_death} hook (NeoForge's {@code LivingDeathEvent}: the health ran out, after
     * armour and a totem): Fabric's {@code ServerLivingEntityEvents.ALLOW_DEATH}, which the Fabric API asks in {@code
     * hurtServer} once the hit leaves the entity dead, with the hit's amount as it came. True when a listener keeps the
     * entity alive: Horizon leaves it at 1 health (D-359).
     */
    public boolean kiln$keptAlive(net.minecraft.world.damagesource.DamageSource source, float amount) {
        return !net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DEATH.invoker()
                .allowDeath(this, source, amount);
    }

    /**
     * The game's: the hit taken, past the guards (the bridge's row lists it in 'also'). Horizon takes the health; this
     * runs the mods' mixins in it with the amount as the hit came, before armour (EnhancedVisuals' splatters, D-325).
     */
    protected void actuallyHurt(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {}
    public void setJumping(boolean p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.setJumping"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final net.minecraft.network.syncher.EntityDataAccessor<java.lang.Float> DATA_HEALTH_ID = new net.minecraft.network.syncher.EntityDataAccessor<>((int) 0, (net.minecraft.network.syncher.EntityDataSerializer) null);
    private static final net.minecraft.network.syncher.EntityDataAccessor<java.util.List<net.minecraft.core.particles.ParticleOptions>> DATA_EFFECT_PARTICLES = new net.minecraft.network.syncher.EntityDataAccessor<>((int) 0, (net.minecraft.network.syncher.EntityDataSerializer) null);
    public java.util.Map<net.minecraft.world.entity.EquipmentSlot, net.minecraft.world.item.ItemStack> lastEquipmentItems;
    public net.minecraft.world.entity.LivingEntity.SwingState swingState;
    public int hurtTime;
    public int hurtDuration;
    public int deathTime;
    protected int attackStrengthTicker;
    public net.minecraft.world.entity.WalkAnimationState walkAnimation;
    public float yBodyRot;
    public float yBodyRotO;
    public float yHeadRot;
    public float yHeadRotO;
    public net.minecraft.world.entity.ElytraAnimationState elytraAnimationState;
    public boolean jumping;
    public float xxa;
    public float yya;
    public float zza;
    public double lerpYHeadRot;
    public int lerpHeadSteps;
    public int fallFlyTicks;
    private net.minecraft.core.BlockPos lastPos;

    /** Kiln's own: the block it last stood in ({@code lastPos}: the portal a player went in by, D-308). */
    public void kiln$lastPos(net.minecraft.core.BlockPos pos) {
        this.lastPos = pos;
    }
    public net.minecraft.world.entity.ai.Brain<? extends net.minecraft.world.entity.LivingEntity> getBrain() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getBrain"); return null; }
    public void kill(net.minecraft.server.level.ServerLevel p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.kill"); }
    public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createLivingAttributes() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.createLivingAttributes"); return new net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder(); }
    public float getSwimAmount(float p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getSwimAmount"); return 0.0F; }
    public void baseTick() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.baseTick"); }
    public boolean isBaby() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isBaby"); return false; }
    public float getAgeScale() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getAgeScale"); return 0.0F; }
    public boolean shouldDropLoot(net.minecraft.server.level.ServerLevel p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.shouldDropLoot"); return false; }
    public net.minecraft.world.entity.LivingEntity getLastHurtByMob() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getLastHurtByMob"); return this; }
    public net.minecraft.world.entity.LivingEntity getLastAttacker() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getLastAttacker"); return this; }
    public int getLastHurtByMobTimestamp() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getLastHurtByMobTimestamp"); return 0; }
    public void setLastHurtByMob(net.minecraft.world.entity.LivingEntity p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.setLastHurtByMob"); }
    public net.minecraft.world.entity.LivingEntity getLastHurtMob() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getLastHurtMob"); return this; }
    public int getLastHurtMobTimestamp() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getLastHurtMobTimestamp"); return 0; }
    public void setLastHurtMob(net.minecraft.world.entity.Entity p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.setLastHurtMob"); }
    public int getNoActionTime() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getNoActionTime"); return 0; }
    public void setNoActionTime(int p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.setNoActionTime"); }
    public void onEquipItem(net.minecraft.world.entity.EquipmentSlot p0, net.minecraft.world.item.ItemStack p1, net.minecraft.world.item.ItemStack p2) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.onEquipItem"); }
    public void remove(net.minecraft.world.entity.Entity.RemovalReason p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.remove"); }
    public net.minecraft.world.entity.item.ItemEntity drop(net.minecraft.world.item.ItemStack p0, boolean p1, net.minecraft.util.Prediction p2) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.drop"); return null; }
    public double getVisibilityPercent(net.minecraft.server.level.ServerLevel p0, net.minecraft.world.entity.Entity p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getVisibilityPercent"); return 0.0; }
    public boolean canBeSeenAsEnemy() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.canBeSeenAsEnemy"); return false; }
    public boolean canBeSeenByAnyone() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.canBeSeenByAnyone"); return false; }
    public boolean removeAllEffects() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.removeAllEffects"); return false; }
    public float getEffectBlendFactor(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> p0, float p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getEffectBlendFactor"); return 0.0F; }
    public boolean canBeAffected(net.minecraft.world.effect.MobEffectInstance p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.canBeAffected"); return false; }
    private void refreshDirtyAttributes() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.refreshDirtyAttributes"); }
    public void dealDefaultKnockback(net.minecraft.world.damagesource.DamageSource p0, float p1, boolean p2) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.dealDefaultKnockback"); }
    private boolean checkTotemDeathProtection(net.minecraft.world.damagesource.DamageSource p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.checkTotemDeathProtection"); return false; }
    public net.minecraft.world.damagesource.DamageSource getLastDamageSource() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getLastDamageSource"); return null; }
    public void makeSound(net.minecraft.sounds.SoundEvent p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.makeSound"); }
    protected void dropAllDeathLoot(net.minecraft.server.level.ServerLevel p0, net.minecraft.world.damagesource.DamageSource p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.dropAllDeathLoot"); }
    protected void dropEquipment(net.minecraft.server.level.ServerLevel p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.dropEquipment"); }
    public void knockback(double p0, double p1, double p2, net.minecraft.world.damagesource.DamageSource p3, float p4, boolean p5) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.knockback"); }
    public void knockback(double p0, double p1, double p2, net.minecraft.world.damagesource.DamageSource p3, float p4) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.knockback"); }
    public float getHurtDir() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getHurtDir"); return 0.0F; }
    public void postPiercingAttack() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.postPiercingAttack"); }
    public java.util.Optional<net.minecraft.core.BlockPos> getLastClimbablePos() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getLastClimbablePos"); return java.util.Optional.empty(); }
    public boolean onClimbable() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.onClimbable"); return false; }
    public void hurtArmor(net.minecraft.world.damagesource.DamageSource p0, float p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.hurtArmor"); }
    public void hurtHelmet(net.minecraft.world.damagesource.DamageSource p0, float p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.hurtHelmet"); }
    public net.minecraft.world.entity.LivingEntity getKillCredit() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getKillCredit"); return this; }
    public float getMaxAbsorption() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getMaxAbsorption"); return 0.0F; }
    public int getStingerCount() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getStingerCount"); return 0; }
    public void setStingerCount(int p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.setStingerCount"); }
    public net.minecraft.world.item.ItemStack getItemHeldByArm(net.minecraft.world.entity.HumanoidArm p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getItemHeldByArm"); return null; }
    public net.minecraft.world.item.ItemStack getWeaponItem() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getWeaponItem"); return null; }
    public net.minecraft.world.item.component.AttackRange getAttackRangeWith(net.minecraft.world.item.ItemStack p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getAttackRangeWith"); return new net.minecraft.world.item.component.AttackRange((float) 0.0F, (float) 0.0F, (float) 0.0F, (float) 0.0F, (float) 0.0F, (float) 0.0F); }
    /** The game's: the item being used, else none (D-358: Dynamic Crosshair copies it every tick). */
    public net.minecraft.world.item.ItemStack getActiveItem() {
        return isUsingItem() ? getUseItem() : net.minecraft.world.item.ItemStack.EMPTY;
    }
    public boolean isHolding(net.minecraft.world.item.Item p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isHolding"); return false; }
    public boolean isHolding(java.util.function.Predicate<net.minecraft.world.item.ItemStack> p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isHolding"); return false; }
    public boolean hasItemInSlot(net.minecraft.world.entity.EquipmentSlot p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.hasItemInSlot"); return false; }
    public float getVoicePitch() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getVoicePitch"); return 0.0F; }
    protected boolean isImmobile() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isImmobile"); return false; }
    public void push(net.minecraft.world.entity.Entity p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.push"); }
    public boolean shouldShowName() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.shouldShowName"); return false; }
    public float getJumpBoostPower() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getJumpBoostPower"); return 0.0F; }
    protected float getWaterSlowDown() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getWaterSlowDown"); return 0.0F; }
    public void travel(net.minecraft.world.phys.Vec3 p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.travel"); }
    public void stopFallFlying() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.stopFallFlying"); }
    public net.minecraft.world.phys.Vec3 getFluidFallingAdjustedMovement(double p0, boolean p1, net.minecraft.world.phys.Vec3 p2) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getFluidFallingAdjustedMovement"); return null; }
    public float getSpeed() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getSpeed"); return 0.0F; }
    protected void tickHeadTurn(float p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.tickHeadTurn"); }
    protected void doPush(net.minecraft.world.entity.Entity p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.doPush"); }
    public boolean isAutoSpinAttack() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isAutoSpinAttack"); return false; }
    public void stopRiding() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.stopRiding"); }
    public boolean hasLineOfSight(net.minecraft.world.entity.Entity p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.hasLineOfSight"); return false; }
    public net.minecraft.world.entity.LivingEntity.SwingDescription getCurrentSwing() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getCurrentSwing"); return null; }
    public float getSwingAnimation(float p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getSwingAnimation"); return 0.0F; }
    public boolean isSwinging() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isSwinging"); return false; }
    public boolean isPushable() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isPushable"); return false; }
    /** The head's yaw, in Java (D-247), as {@link Entity#setPos}: the game's own turns are the game's. */
    @Override
    public void setYHeadRot(float yHeadRot) {
        this.yHeadRot = yHeadRot;
    }
    public void setYBodyRot(float p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.setYBodyRot"); }
    public float getAbsorptionAmount() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getAbsorptionAmount"); return 0.0F; }
    public void setAbsorptionAmount(float p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.setAbsorptionAmount"); }
    public net.minecraft.world.entity.HumanoidArm getMainArm() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getMainArm"); return null; }
    /** Whether an item is being used: Kiln knows of one only where it set {@link #useItem} (D-358). */
    public boolean isUsingItem() {
        return useItem != null && !useItem.isEmpty();
    }
    public net.minecraft.world.InteractionHand getUsedItemHand() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getUsedItemHand"); return null; }
    public net.minecraft.world.entity.item.ItemEntity createItemStackToDrop(net.minecraft.world.item.ItemStack p0, boolean p1, boolean p2) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.createItemStackToDrop"); return null; }
    public void startUsingItem(net.minecraft.world.InteractionHand p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.startUsingItem"); }
    public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.onSyncedDataUpdated"); }
    public void lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor p0, net.minecraft.world.phys.Vec3 p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.lookAt"); }
    public float getPreciseBodyRotation(float p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getPreciseBodyRotation"); return 0.0F; }
    protected void completeUsingItem() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.completeUsingItem"); }
    /** The item being used: none, as the game starts it (Horizon uses items; Shoulder Surfing reads it each tick, D-282). */
    public net.minecraft.world.item.ItemStack getUseItem() { return useItem; }
    public int getUseItemRemainingTicks() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getUseItemRemainingTicks"); return 0; }
    public int getTicksUsingItem() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getTicksUsingItem"); return 0; }
    public void releaseUsingItem() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.releaseUsingItem"); }
    public void stopUsingItem() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.stopUsingItem"); }
    public boolean isBlocking() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isBlocking"); return false; }
    public net.minecraft.world.item.ItemStack getItemBlockingWith() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getItemBlockingWith"); return null; }
    public boolean isSuppressingSlidingDownLadder() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isSuppressingSlidingDownLadder"); return false; }
    public boolean isVisuallySwimming() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isVisuallySwimming"); return false; }
    public int getFallFlyingTicks() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getFallFlyingTicks"); return 0; }
    public boolean randomTeleport(double p0, double p1, double p2, boolean p3, java.util.function.Predicate<net.minecraft.world.level.block.state.BlockState> p4) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.randomTeleport"); return false; }
    public boolean isAffectedByPotions() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isAffectedByPotions"); return false; }
    protected net.minecraft.world.entity.EntityDimensions getDefaultDimensions(net.minecraft.world.entity.Pose p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getDefaultDimensions"); return null; }
    public com.google.common.collect.ImmutableList<net.minecraft.world.entity.Pose> getDismountPoses() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getDismountPoses"); return com.google.common.collect.ImmutableList.of(); }
    public net.minecraft.world.phys.AABB getLocalBoundsForPose(net.minecraft.world.entity.Pose p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getLocalBoundsForPose"); return null; }
    public void setSleepingPos(net.minecraft.core.BlockPos p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.setSleepingPos"); }
    public boolean isSleeping() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isSleeping"); return false; }
    public net.minecraft.core.Direction getBedOrientation() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getBedOrientation"); return null; }
    public void onEquippedItemBroken(net.minecraft.world.item.ItemStack p0, net.minecraft.world.entity.EquipmentSlot p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.onEquippedItemBroken"); }
    public net.minecraft.world.entity.EquipmentSlot getEquipmentSlotForItem(net.minecraft.world.item.ItemStack p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getEquipmentSlotForItem"); return null; }
    public boolean isEquippableInSlot(net.minecraft.world.item.ItemStack p0, net.minecraft.world.entity.EquipmentSlot p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isEquippableInSlot"); return false; }
    public boolean canFreeze() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.canFreeze"); return false; }
    public boolean isCurrentlyGlowing() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isCurrentlyGlowing"); return false; }
    public void recreateFromPacket(net.minecraft.network.protocol.game.ClientboundAddEntityPacket p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.recreateFromPacket"); }
    public float maxUpStep() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.maxUpStep"); return 0.0F; }
    public void lerpHeadRotationStep(int p0, double p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.lerpHeadRotationStep"); }
    public boolean hasInfiniteMaterials() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.hasInfiniteMaterials"); return false; }
    public boolean isInvulnerableTo(net.minecraft.server.level.ServerLevel p0, net.minecraft.world.damagesource.DamageSource p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.isInvulnerableTo"); return false; }
    public static boolean canGlideUsing(net.minecraft.world.item.ItemStack p0, net.minecraft.world.entity.EquipmentSlot p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.canGlideUsing"); return false; }
    public static class SwingState {
        public int ticks;
        public SwingState() {  }
        // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
        public net.minecraft.world.entity.LivingEntity.SwingDescription currentSwing;
        // End of what tools/kiln-stubs.py generated.
    }
    public static record SwingDescription(net.minecraft.world.InteractionHand hand, net.minecraft.world.item.component.SwingAnimation animation, int durationTicks) {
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
    protected boolean dead;
    protected int noActionTime;
    protected net.minecraft.world.item.ItemStack useItem = net.minecraft.world.item.ItemStack.EMPTY;
    protected net.minecraft.world.entity.ai.Brain<?> brain;
    protected net.minecraft.world.entity.EntityEquipment equipment;
    protected void tickDeath() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.tickDeath"); }
    public net.minecraft.world.entity.player.Player getLastHurtByPlayer() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getLastHurtByPlayer"); return null; }
    public boolean dropFromGiftLootTable(net.minecraft.server.level.ServerLevel p0, net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> p1, java.util.function.BiConsumer<net.minecraft.server.level.ServerLevel, net.minecraft.world.item.ItemStack> p2) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.dropFromGiftLootTable"); return false; }
    protected float getSoundVolume() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getSoundVolume"); return 0.0F; }
    public void calculateEntityAnimation(boolean p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.calculateEntityAnimation"); }
    protected float getFlyingSpeed() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getFlyingSpeed"); return 0.0F; }
    protected boolean wouldNotSuffocateAtTargetPose(net.minecraft.world.entity.Pose p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.wouldNotSuffocateAtTargetPose"); return false; }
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
    public int damageCooldownTime;
    protected float lastHurt;
    private int lastHurtMobTimestamp;
    public boolean canBreatheUnderwater() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.canBreatheUnderwater"); return false; }
    public void setLastHurtByPlayer(net.minecraft.world.entity.player.Player p0, int p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.setLastHurtByPlayer"); }
    public void onRemoval(net.minecraft.world.entity.Entity.RemovalReason p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.onRemoval"); }
    protected boolean dropFromLootTable(net.minecraft.server.level.ServerLevel p0, net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> p1, java.util.function.Function<net.minecraft.world.level.storage.loot.LootParams.Builder, net.minecraft.world.level.storage.loot.LootParams> p2, java.util.function.BiConsumer<net.minecraft.server.level.ServerLevel, net.minecraft.world.item.ItemStack> p3) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.dropFromLootTable"); return false; }
    public net.minecraft.world.entity.LivingEntity.Fallsounds getFallSounds() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getFallSounds"); return null; }
    public void resetCurrentImpulseContext() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.resetCurrentImpulseContext"); }
    protected void onBelowWorld() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.onBelowWorld"); }
    public void jumpOutOfFluid(double p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.jumpOutOfFluid"); }
    protected void pushEntities() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.pushEntities"); }
    public boolean randomTeleport(double p0, double p1, double p2, boolean p3, net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> p4) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.randomTeleport"); return false; }
    public void setRecordPlayingNearby(net.minecraft.core.BlockPos p0, boolean p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.setRecordPlayingNearby"); }
    public java.util.Optional<net.minecraft.core.BlockPos> getSleepingPos() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getSleepingPos"); return java.util.Optional.empty(); }
    public boolean startSleeping(net.minecraft.core.BlockPos p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.startSleeping"); return false; }
    public void stopSleeping() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.stopSleeping"); }
    public net.minecraft.world.item.ItemStack getProjectile(net.minecraft.world.item.ItemStack p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.getProjectile"); return null; }
    public net.minecraft.world.waypoints.Waypoint.Icon waypointIcon() { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.waypointIcon"); return null; }
    public static record Fallsounds(net.minecraft.sounds.SoundEvent small, net.minecraft.sounds.SoundEvent big) {
    }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void setLastHurtByPlayer(net.minecraft.world.entity.EntityReference<net.minecraft.world.entity.player.Player> p0, int p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.setLastHurtByPlayer"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.defineSynchedData"); }
    public void spawnItemParticles(net.minecraft.world.item.ItemStack p0, int p1) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.spawnItemParticles"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    protected int decreaseAirSupply(int p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.decreaseAirSupply"); return 0; }
    protected int increaseAirSupply(int p0) { kiln.Missing.called("net.minecraft.world.entity.LivingEntity.increaseAirSupply"); return 0; }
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
