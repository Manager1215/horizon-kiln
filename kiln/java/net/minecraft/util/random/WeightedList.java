package net.minecraft.util.random;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.util.RandomSource;

/** Kiln's stand-in for {@code WeightedList}: entries with weights, one picked by chance (D-343). */
public class WeightedList<E> {
    private final List<Weighted<E>> entries;
    private final int total;

    public WeightedList() {
        this(List.of());
    }

    WeightedList(List<Weighted<E>> entries) {
        this.entries = List.copyOf(entries);
        int sum = 0;
        for (Weighted<E> entry : entries) {
            sum += entry.weight();
        }
        this.total = sum;
    }

    public static <E> WeightedList<E> of() {
        return new WeightedList<>();
    }

    public static <E> WeightedList<E> of(E value) {
        return new WeightedList<>(List.of(new Weighted<>(value, 1)));
    }

    @SafeVarargs
    public static <E> WeightedList<E> of(E... values) {
        List<Weighted<E>> list = new ArrayList<>();
        for (E value : values) {
            list.add(new Weighted<>(value, 1));
        }
        return new WeightedList<>(list);
    }

    @SafeVarargs
    public static <E> WeightedList<E> of(Weighted<E>... entries) {
        return new WeightedList<>(List.of(entries));
    }

    public static <E> WeightedList<E> of(List<Weighted<E>> entries) {
        return new WeightedList<>(entries);
    }

    public static <E> Builder<E> builder() {
        return new Builder<>();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public Optional<E> getRandom(RandomSource random) {
        if (total <= 0) {
            return Optional.empty();
        }
        int pick = random.nextInt(total);
        for (Weighted<E> entry : entries) {
            pick -= entry.weight();
            if (pick < 0) {
                return Optional.of(entry.value());
            }
        }
        return Optional.empty();
    }

    public E getRandomOrThrow(RandomSource random) {
        return getRandom(random).orElseThrow(() -> new IllegalStateException("Weighted list has no elements"));
    }

    public List<Weighted<E>> unwrap() {
        return entries;
    }

    private static <E> Codec<Weighted<E>> entryCodec(MapCodec<E> value) {
        return com.mojang.serialization.codecs.RecordCodecBuilder.create(i -> i.group(
                value.forGetter(Weighted::value),
                Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("weight", 1).forGetter(Weighted::weight))
                .apply(i, (v, w) -> new Weighted<>(v, w)));
    }

    public static <E> Codec<WeightedList<E>> codec(Codec<E> codec) {
        return codec(codec.fieldOf("data"));
    }

    public static <E> Codec<WeightedList<E>> codec(MapCodec<E> codec) {
        return entryCodec(codec).listOf().xmap(WeightedList::new, WeightedList::unwrap);
    }

    public static <E> Codec<WeightedList<E>> nonEmptyCodec(Codec<E> codec) {
        return codec(codec).validate(list -> list.isEmpty()
                ? DataResult.error(() -> "Weighted list must have contents")
                : DataResult.success(list));
    }

    public static class Builder<E> {
        private final List<Weighted<E>> entries = new ArrayList<>();

        public Builder() {}

        public Builder<E> add(E value) {
            return add(value, 1);
        }

        public Builder<E> add(E value, int weight) {
            entries.add(new Weighted<>(value, weight));
            return this;
        }

        public WeightedList<E> build() {
            return new WeightedList<>(entries);
        }
    }
}
