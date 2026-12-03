package net.minecraft.world.item.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Kiln's stand-in for {@code SuspiciousStewEffects}: the effects a suspicious stew gives ({@code
 * minecraft:suspicious_stew_effects}), as the game saves them: a list of {@code {id, duration}}, the duration in ticks
 * (160 when it isn't saved). Eating one is the game's: Kiln doesn't apply them itself.
 */
public record SuspiciousStewEffects(List<SuspiciousStewEffects.Entry> effects) implements ConsumableListener,
        TooltipProvider {
    public static final SuspiciousStewEffects EMPTY = new SuspiciousStewEffects(List.of());
    public static final Codec<SuspiciousStewEffects> CODEC =
            Entry.CODEC.listOf().xmap(SuspiciousStewEffects::new, SuspiciousStewEffects::effects);

    public SuspiciousStewEffects {
        effects = List.copyOf(effects);
    }

    /** With {@code entry} after the others. */
    public SuspiciousStewEffects withEffectAdded(Entry entry) {
        List<Entry> more = new java.util.ArrayList<>(effects);
        more.add(entry);
        return new SuspiciousStewEffects(more);
    }

    public void onConsume(net.minecraft.world.level.Level p0, net.minecraft.world.entity.LivingEntity p1, net.minecraft.world.item.ItemStack p2, net.minecraft.world.item.component.Consumable p3) { kiln.Missing.called("net.minecraft.world.item.component.SuspiciousStewEffects.onConsume"); }
    public void addToTooltip(net.minecraft.world.item.Item.TooltipContext p0, java.util.function.Consumer<net.minecraft.network.chat.Component> p1, net.minecraft.world.item.TooltipFlag p2, net.minecraft.core.component.DataComponentGetter p3) { kiln.Missing.called("net.minecraft.world.item.component.SuspiciousStewEffects.addToTooltip"); }

    /** One effect: which, and for how many ticks. */
    public record Entry(Holder<MobEffect> effect, int duration) {
        public static final int DEFAULT_DURATION = 160;
        public static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.MOB_EFFECT.holderByNameCodec().fieldOf("id").forGetter(Entry::effect),
                Codec.INT.optionalFieldOf("duration", DEFAULT_DURATION).forGetter(Entry::duration))
                .apply(i, Entry::new));
        public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.world.item.component.SuspiciousStewEffects.Entry> STREAM_CODEC = kiln.Constants.streamCodec("net.minecraft.world.item.component.SuspiciousStewEffects.Entry.STREAM_CODEC");

        public MobEffectInstance createEffectInstance() {
            return new MobEffectInstance(effect, duration);
        }
    }
}
