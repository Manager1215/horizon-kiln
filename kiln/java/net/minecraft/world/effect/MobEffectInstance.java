package net.minecraft.world.effect;

import java.util.Objects;
import net.minecraft.core.Holder;

/**
 * Kiln's stand-in for {@code MobEffectInstance}: an effect on an entity, how long it lasts (in ticks, -1 for ever),
 * its amplifier (0 is level I), whether it is ambient (a beacon's), shows its particles and its icon.
 */
public class MobEffectInstance implements Comparable<MobEffectInstance> {
    public static final int INFINITE_DURATION = -1;
    public static final int MIN_AMPLIFIER = 0;
    public static final int MAX_AMPLIFIER = 255;
    /**
     * As the game's (D-343): {@code id} (a mob effect's id), {@code amplifier}, {@code duration}, {@code ambient},
     * {@code show_particles} and {@code show_icon} (as the particles when absent). A hidden effect isn't read.
     */
    public static final com.mojang.serialization.Codec<MobEffectInstance> CODEC =
            com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
                    net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT.holderByNameCodec().fieldOf("id")
                            .forGetter(MobEffectInstance::getEffect),
                    com.mojang.serialization.Codec.intRange(MIN_AMPLIFIER, MAX_AMPLIFIER)
                            .optionalFieldOf("amplifier", 0).forGetter(MobEffectInstance::getAmplifier),
                    com.mojang.serialization.Codec.INT.optionalFieldOf("duration", 0)
                            .forGetter(MobEffectInstance::getDuration),
                    com.mojang.serialization.Codec.BOOL.optionalFieldOf("ambient", false)
                            .forGetter(MobEffectInstance::isAmbient),
                    com.mojang.serialization.Codec.BOOL.optionalFieldOf("show_particles", true)
                            .forGetter(MobEffectInstance::isVisible),
                    com.mojang.serialization.Codec.BOOL.optionalFieldOf("show_icon")
                            .forGetter(e -> java.util.Optional.of(e.showIcon())))
                    .apply(i, (effect, amplifier, duration, ambient, particles, icon) -> new MobEffectInstance(
                            effect, duration, amplifier, ambient, particles, icon.orElse(particles))));

    private final Holder<MobEffect> effect;
    private int duration;
    private int amplifier;
    private boolean ambient;
    private boolean visible;
    private boolean showIcon;
    private MobEffectInstance hiddenEffect;

    public MobEffectInstance(Holder<MobEffect> effect) {
        this(effect, 0, 0);
    }

    public MobEffectInstance(Holder<MobEffect> effect, int duration) {
        this(effect, duration, 0);
    }

    public MobEffectInstance(Holder<MobEffect> effect, int duration, int amplifier) {
        this(effect, duration, amplifier, false, true);
    }

    public MobEffectInstance(Holder<MobEffect> effect, int duration, int amplifier, boolean ambient, boolean visible) {
        this(effect, duration, amplifier, ambient, visible, visible);
    }

    public MobEffectInstance(Holder<MobEffect> effect, int duration, int amplifier, boolean ambient, boolean visible,
            boolean showIcon) {
        this(effect, duration, amplifier, ambient, visible, showIcon, null);
    }

    public MobEffectInstance(Holder<MobEffect> effect, int duration, int amplifier, boolean ambient, boolean visible,
            boolean showIcon, MobEffectInstance hiddenEffect) {
        this.effect = effect;
        this.duration = duration;
        this.amplifier = Math.max(MIN_AMPLIFIER, Math.min(MAX_AMPLIFIER, amplifier));
        this.ambient = ambient;
        this.visible = visible;
        this.showIcon = showIcon;
        this.hiddenEffect = hiddenEffect;
    }

    public MobEffectInstance(MobEffectInstance other) {
        this(other.effect, other.duration, other.amplifier, other.ambient, other.visible, other.showIcon,
                other.hiddenEffect == null ? null : new MobEffectInstance(other.hiddenEffect));
    }

    public Holder<MobEffect> getEffect() {
        return effect;
    }

    public int getDuration() {
        return duration;
    }

    public int getAmplifier() {
        return amplifier;
    }

    public boolean isAmbient() {
        return ambient;
    }

    public boolean isVisible() {
        return visible;
    }

    public boolean showIcon() {
        return showIcon;
    }

    public boolean isInfiniteDuration() {
        return duration == INFINITE_DURATION;
    }

    /** Over within {@code ticks} (never, when it lasts for ever). */
    public boolean endsWithin(int ticks) {
        return !isInfiniteDuration() && duration <= ticks;
    }

    public boolean is(Holder<MobEffect> other) {
        return effect.equals(other) || effect.value() == other.value();
    }

    public String getDescriptionId() {
        return effect.value().getDescriptionId();
    }

    @Override
    public String toString() {
        String s = getDescriptionId() + (amplifier > 0 ? " x " + (amplifier + 1) : "") + ", Duration: "
                + (isInfiniteDuration() ? "infinite" : Integer.toString(duration));
        if (!visible) {
            s += ", Particles: false";
        }
        if (!showIcon) {
            s += ", Show Icon: false";
        }
        return s;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof MobEffectInstance e && duration == e.duration && amplifier == e.amplifier
                && ambient == e.ambient && visible == e.visible && showIcon == e.showIcon && effect.value() == e.effect.value();
    }

    @Override
    public int hashCode() {
        return Objects.hash(effect.value(), duration, amplifier, ambient);
    }

    /** Ambient ones after the rest, then shorter before longer. */
    @Override
    public int compareTo(MobEffectInstance other) {
        int c = Boolean.compare(ambient, other.ambient);
        return c != 0 ? c : Integer.compare(duration, other.duration);
    }

    /**
     * The game's {@code update}: {@code takeOver}, the same effect given again, replaces this one when it is stronger
     * (this one hidden under it when it lasts longer) or as strong and longer; a weaker, longer one is hidden under
     * this one. Whether this one changed. The duration is written as a field, as the game's (Status Effect Bars
     * injects at that write, D-304).
     */
    public boolean update(MobEffectInstance takeOver) {
        boolean changed = false;
        if (takeOver.amplifier > this.amplifier) {
            if (takeOver.isShorterDurationThan(this)) {
                MobEffectInstance oldHidden = this.hiddenEffect;
                this.hiddenEffect = new MobEffectInstance(this);
                this.hiddenEffect.hiddenEffect = oldHidden;
            }
            this.amplifier = takeOver.amplifier;
            this.duration = takeOver.duration;
            changed = true;
        } else if (this.isShorterDurationThan(takeOver)) {
            if (takeOver.amplifier == this.amplifier) {
                this.duration = takeOver.duration;
                changed = true;
            } else if (this.hiddenEffect == null) {
                this.hiddenEffect = new MobEffectInstance(takeOver);
            } else {
                this.hiddenEffect.update(takeOver);
            }
        }
        if (!takeOver.ambient && this.ambient || changed) {
            this.ambient = takeOver.ambient;
            changed = true;
        }
        if (takeOver.visible != this.visible) {
            this.visible = takeOver.visible;
            changed = true;
        }
        if (takeOver.showIcon != this.showIcon) {
            this.showIcon = takeOver.showIcon;
            changed = true;
        }
        return changed;
    }

    /** The game's: whether this one ends before {@code other} (an infinite one never does). */
    private boolean isShorterDurationThan(MobEffectInstance other) {
        return !isInfiniteDuration() && (duration < other.duration || other.isInfiniteDuration());
    }

    /** The game's: {@code other}'s duration, amplifier and flags taken (a hidden effect coming back). */
    private void setDetailsFrom(MobEffectInstance other) {
        this.duration = other.duration;
        this.amplifier = other.amplifier;
        this.ambient = other.ambient;
        this.visible = other.visible;
        this.showIcon = other.showIcon;
    }

    /** Kiln's own: as the game said with the tick (it keeps no icon flag of its own: the icon shows with the particles). */
    public void kiln$set(int duration, int amplifier, boolean ambient, boolean visible) {
        this.duration = duration;
        this.amplifier = amplifier;
        this.ambient = ambient;
        this.visible = visible;
        this.showIcon = visible;
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.world.effect.MobEffectInstance> STREAM_CODEC = kiln.Constants.streamCodec("net.minecraft.world.effect.MobEffectInstance.STREAM_CODEC");
    private net.minecraft.world.effect.MobEffectInstance.BlendState blendState;
    public float getBlendFactor(net.minecraft.world.entity.LivingEntity p0, float p1) { kiln.Missing.called("net.minecraft.world.effect.MobEffectInstance.getBlendFactor"); return 0.0F; }
    public boolean tickServer(net.minecraft.server.level.ServerLevel p0, net.minecraft.world.entity.LivingEntity p1, java.lang.Runnable p2) { kiln.Missing.called("net.minecraft.world.effect.MobEffectInstance.tickServer"); return false; }
    public void skipBlending() { kiln.Missing.called("net.minecraft.world.effect.MobEffectInstance.skipBlending"); }
    public static class BlendState {
        public void tick(net.minecraft.world.effect.MobEffectInstance p0) { kiln.Missing.called("net.minecraft.world.effect.MobEffectInstance.BlendState.tick"); }
        protected BlendState() {  }
    }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public int mapDuration(it.unimi.dsi.fastutil.ints.Int2IntFunction p0) { kiln.Missing.called("net.minecraft.world.effect.MobEffectInstance.mapDuration"); return 0; }
    // End of what tools/kiln-stubs.py generated.
}
