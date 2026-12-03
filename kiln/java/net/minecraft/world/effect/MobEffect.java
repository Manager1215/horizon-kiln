package net.minecraft.world.effect;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for {@code MobEffect}: a kind of effect, registered by id, with its category and colour. Kiln knows
 * the game's own effects by id and category, not their colours.
 */
public class MobEffect {
    private final MobEffectCategory category;
    /** Its colour, RGB; -1 for one of the game's, whose colour Kiln doesn't know. */
    private final int color;
    private final boolean instantaneous;
    private String descriptionId;

    protected MobEffect(MobEffectCategory category, int color) {
        this(category, color, false);
    }

    protected MobEffect(MobEffectCategory category, int color, ParticleOptions particle) {
        this(category, color, false);
    }

    private MobEffect(MobEffectCategory category, int color, boolean instantaneous) {
        this.category = category;
        this.color = color;
        this.instantaneous = instantaneous;
    }

    /** Kiln's own: the registry's entry for {@code id}; for one no Java mod registered, an entry of its own. */
    public static net.minecraft.core.Holder<MobEffect> kiln$entry(Identifier id) {
        return BuiltInRegistries.MOB_EFFECT.get(id).<net.minecraft.core.Holder<MobEffect>>map(h -> h)
                .orElseGet(() -> UNKNOWN.computeIfAbsent(id, i -> net.minecraft.core.Holder.Reference.kiln$of(
                        net.minecraft.resources.ResourceKey.create(BuiltInRegistries.MOB_EFFECT.key(), i),
                        new MobEffect(null, -1, false))));
    }

    /** The game's effects of content mods Java doesn't know, by id. */
    private static final java.util.Map<Identifier, net.minecraft.core.Holder<MobEffect>> UNKNOWN =
            new java.util.concurrent.ConcurrentHashMap<>();

    /** Kiln's own: one of the game's effects. */
    static MobEffect kiln$game(MobEffectCategory category, boolean instantaneous) {
        return new MobEffect(category, -1, instantaneous);
    }

    /** Its category; for a content mod's effect Java doesn't know, none (said once in Kiln's log). */
    public MobEffectCategory getCategory() {
        if (category == null) {
            kiln.Missing.called("the category of a content mod's effect");
        }
        return category;
    }

    public boolean isBeneficial() {
        return category == MobEffectCategory.BENEFICIAL;
    }

    /** The game's effects' colours, by id, as the game sent them ({@link #kiln$colors}). */
    private static volatile java.util.Map<String, Integer> gameColors = java.util.Map.of();

    /** Kiln's own: the game's {@code effect_colors} line, {@code <id>=<rgb>} joined by {@code ;} (D-291). */
    public static void kiln$colors(String line) {
        java.util.Map<String, Integer> read = new java.util.HashMap<>();
        for (String part : line.split(";")) {
            int eq = part.indexOf('=');
            if (eq > 0) {
                try {
                    read.put(part.substring(0, eq), Integer.parseInt(part.substring(eq + 1)));
                } catch (NumberFormatException e) {
                    // left out
                }
            }
        }
        gameColors = java.util.Map.copyOf(read);
    }

    /**
     * Its colour, RGB: a mod's own; for one of the game's, the game's (Status Effect Bars' bar); 0 when the game
     * didn't say it (said once in Kiln's log).
     */
    public int getColor() {
        if (color == -1) {
            Identifier id = BuiltInRegistries.MOB_EFFECT.getKey(this);
            if (id == null) {
                for (var e : UNKNOWN.entrySet()) {
                    if (e.getValue().value() == this) {
                        id = e.getKey();
                    }
                }
            }
            Integer game = id == null ? null : gameColors.get(id.toString());
            if (game != null) {
                return game;
            }
            kiln.Missing.called("the colour of the game's effects");
            return 0;
        }
        return color;
    }

    /** Applied at once and gone (instant health and damage, saturation), rather than over time. */
    public boolean isInstantaneous() {
        return instantaneous;
    }

    /** {@code effect.<namespace>.<path>}, from its id. */
    public String getDescriptionId() {
        if (descriptionId == null) {
            Identifier id = BuiltInRegistries.MOB_EFFECT.getKey(this);
            if (id == null) {
                id = UNKNOWN.entrySet().stream().filter(e -> e.getValue().value() == this).map(java.util.Map.Entry::getKey)
                        .findFirst().orElse(null);
            }
            descriptionId = id == null ? "effect.unregistered" : "effect." + id.getNamespace() + "." + id.getPath().replace('/', '.');
        }
        return descriptionId;
    }

    public Component getDisplayName() {
        return Component.translatable(getDescriptionId());
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final int AMBIENT_ALPHA = 0;
    public java.util.function.Function<net.minecraft.world.effect.MobEffectInstance, net.minecraft.core.particles.ParticleOptions> particleFactory;
    public void applyInstantaneousEffect(net.minecraft.server.level.ServerLevel p0, net.minecraft.world.entity.Entity p1, net.minecraft.world.entity.Entity p2, net.minecraft.world.entity.LivingEntity p3, int p4, double p5) { kiln.Missing.called("net.minecraft.world.effect.MobEffect.applyInstantaneousEffect"); }
    public void createModifiers(int p0, java.util.function.BiConsumer<net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute>, net.minecraft.world.entity.ai.attributes.AttributeModifier> p1) { kiln.Missing.called("net.minecraft.world.effect.MobEffect.createModifiers"); }
    public void removeAttributeModifiers(net.minecraft.world.entity.ai.attributes.AttributeMap p0) { kiln.Missing.called("net.minecraft.world.effect.MobEffect.removeAttributeModifiers"); }
    public void addAttributeModifiers(net.minecraft.world.entity.ai.attributes.AttributeMap p0, int p1) { kiln.Missing.called("net.minecraft.world.effect.MobEffect.addAttributeModifiers"); }
    public net.minecraft.core.particles.ParticleOptions createParticleOptions(net.minecraft.world.effect.MobEffectInstance p0) { kiln.Missing.called("net.minecraft.world.effect.MobEffect.createParticleOptions"); return null; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.world.effect.MobEffect addAttributeModifier(net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> p0, net.minecraft.resources.Identifier p1, double p2, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation p3) { kiln.Missing.called("net.minecraft.world.effect.MobEffect.addAttributeModifier"); return this; }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void onEffectStarted(net.minecraft.world.entity.LivingEntity p0, int p1) { kiln.Missing.called("net.minecraft.world.effect.MobEffect.onEffectStarted"); }
    public net.minecraft.world.effect.MobEffect withSoundOnAdded(net.minecraft.sounds.SoundEvent p0) { kiln.Missing.called("net.minecraft.world.effect.MobEffect.withSoundOnAdded"); return this; }
    // End of what tools/kiln-stubs.py generated.
}
