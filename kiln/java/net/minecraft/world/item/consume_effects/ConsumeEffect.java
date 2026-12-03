package net.minecraft.world.item.consume_effects;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Kiln's stand-in for {@code ConsumeEffect} (D-343): what eating or drinking an item does, read from data by its
 * {@code type}. Kiln reads {@code minecraft:apply_effects} (WorldWeaver's item definitions, Better Nether's
 * medicines); another type is refused by name. Applying it is the game's (kiln.ItemFacts).
 */
public interface ConsumeEffect {
    Codec<ConsumeEffect> CODEC = Codec.STRING.<ConsumeEffect.Type<?>>comapFlatMap(id -> switch (id) {
        case "apply_effects", "minecraft:apply_effects" -> DataResult.<ConsumeEffect.Type<?>>success(Type.APPLY_EFFECTS);
        default -> DataResult.<ConsumeEffect.Type<?>>error(() -> "Kiln reads no consume effect of the type " + id + " yet");
    }, type -> "minecraft:apply_effects").dispatch("type", ConsumeEffect::getType, Type::codec);

    ConsumeEffect.Type<? extends ConsumeEffect> getType();

    boolean apply(net.minecraft.world.level.Level level, net.minecraft.world.item.ItemStack stack,
            net.minecraft.world.entity.LivingEntity entity);

    public static record Type<T extends ConsumeEffect>(MapCodec<T> codec,
            StreamCodec<RegistryFriendlyByteBuf, T> streamCodec) {
        public static final Type<ApplyStatusEffectsConsumeEffect> APPLY_EFFECTS = new Type<>(
                RecordCodecBuilder.mapCodec(i -> i.group(
                        net.minecraft.world.effect.MobEffectInstance.CODEC.listOf().fieldOf("effects")
                                .forGetter(ApplyStatusEffectsConsumeEffect::effects),
                        Codec.floatRange(0.0F, 1.0F).optionalFieldOf("probability", 1.0F)
                                .forGetter(ApplyStatusEffectsConsumeEffect::probability))
                        .apply(i, ApplyStatusEffectsConsumeEffect::new)),
                kiln.Constants.streamCodec("net.minecraft.world.item.consume_effects.ConsumeEffect.Type.streamCodec"));
    }
}
