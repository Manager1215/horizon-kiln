package net.fabricmc.fabric.api.gamerule.v1;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.serialization.Codec;
import java.util.function.ToIntFunction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.KilnGameRules;

/**
 * Kiln's stand-in for Fabric API's {@code GameRuleBuilder} (D-272): a mod's game rule, started by reflection by Always
 * Drop Loot (its {@code forDouble}). Kiln keeps the rule's default value; it has no game rules screen or command for a
 * rule yet, so the rest of what is given (category, codec, argument type) is taken and left out.
 */
public class GameRuleBuilder<T> {
    protected final T defaultValue;
    protected GameRuleCategory category = GameRuleCategory.MISC;

    protected GameRuleBuilder(T defaultValue) {
        this.defaultValue = defaultValue;
    }

    public static BooleanRuleBuilder forBoolean(boolean defaultValue) {
        return new BooleanRuleBuilder(defaultValue);
    }

    public static IntegerRuleBuilder forInteger(int defaultValue) {
        return new IntegerRuleBuilder(defaultValue);
    }

    public static DoubleRuleBuilder forDouble(double defaultValue) {
        return new DoubleRuleBuilder(defaultValue);
    }

    public static <E extends Enum<E>> EnumRuleBuilder<E> forEnum(E defaultValue) {
        return new EnumRuleBuilder<>(defaultValue);
    }

    public GameRuleBuilder<T> category(GameRuleCategory category) {
        this.category = category;
        return this;
    }

    public GameRuleBuilder<T> codec(Codec<T> codec) {
        return this;
    }

    public GameRuleBuilder<T> argumentType(ArgumentType<T> argumentType) {
        return this;
    }

    public GameRuleBuilder<T> commandResultSupplier(ToIntFunction<T> commandResultSupplier) {
        return this;
    }

    public GameRuleBuilder<T> requiredFeatures(FeatureFlagSet requiredFeatures) {
        return this;
    }

    public GameRule<T> build() {
        return KilnGameRules.make(defaultValue);
    }

    public GameRule<T> buildAndRegister(Identifier id) {
        return build();
    }

    public abstract static class NumberRuleBuilder<N extends Number> extends GameRuleBuilder<N> {
        protected NumberRuleBuilder(N defaultValue) {
            super(defaultValue);
        }

        public NumberRuleBuilder<N> minValue(N minValue) {
            return this;
        }

        public NumberRuleBuilder<N> range(N min, N max) {
            return this;
        }
    }

    public static final class BooleanRuleBuilder extends GameRuleBuilder<Boolean> {
        BooleanRuleBuilder(boolean defaultValue) {
            super(defaultValue);
        }

        @Override
        public BooleanRuleBuilder category(GameRuleCategory category) {
            super.category(category);
            return this;
        }

        @Override
        public BooleanRuleBuilder codec(Codec<Boolean> codec) {
            return this;
        }

        @Override
        public BooleanRuleBuilder argumentType(ArgumentType<Boolean> argumentType) {
            return this;
        }

        @Override
        public BooleanRuleBuilder commandResultSupplier(ToIntFunction<Boolean> commandResultSupplier) {
            return this;
        }

        @Override
        public BooleanRuleBuilder requiredFeatures(FeatureFlagSet requiredFeatures) {
            return this;
        }
    }

    public static final class IntegerRuleBuilder extends NumberRuleBuilder<Integer> {
        IntegerRuleBuilder(int defaultValue) {
            super(defaultValue);
        }

        @Override
        public IntegerRuleBuilder category(GameRuleCategory category) {
            super.category(category);
            return this;
        }

        @Override
        public IntegerRuleBuilder codec(Codec<Integer> codec) {
            return this;
        }

        @Override
        public IntegerRuleBuilder argumentType(ArgumentType<Integer> argumentType) {
            return this;
        }

        @Override
        public IntegerRuleBuilder commandResultSupplier(ToIntFunction<Integer> commandResultSupplier) {
            return this;
        }

        @Override
        public IntegerRuleBuilder requiredFeatures(FeatureFlagSet requiredFeatures) {
            return this;
        }

        @Override
        public IntegerRuleBuilder minValue(Integer minValue) {
            return this;
        }

        @Override
        public IntegerRuleBuilder range(Integer min, Integer max) {
            return this;
        }
    }

    public static final class DoubleRuleBuilder extends NumberRuleBuilder<Double> {
        DoubleRuleBuilder(double defaultValue) {
            super(defaultValue);
        }

        @Override
        public DoubleRuleBuilder category(GameRuleCategory category) {
            super.category(category);
            return this;
        }

        @Override
        public DoubleRuleBuilder codec(Codec<Double> codec) {
            return this;
        }

        @Override
        public DoubleRuleBuilder argumentType(ArgumentType<Double> argumentType) {
            return this;
        }

        @Override
        public DoubleRuleBuilder commandResultSupplier(ToIntFunction<Double> commandResultSupplier) {
            return this;
        }

        @Override
        public DoubleRuleBuilder requiredFeatures(FeatureFlagSet requiredFeatures) {
            return this;
        }

        @Override
        public DoubleRuleBuilder minValue(Double minValue) {
            return this;
        }

        @Override
        public DoubleRuleBuilder range(Double min, Double max) {
            return this;
        }
    }

    public static final class EnumRuleBuilder<E extends Enum<E>> extends GameRuleBuilder<E> {
        EnumRuleBuilder(E defaultValue) {
            super(defaultValue);
        }

        @Override
        public EnumRuleBuilder<E> category(GameRuleCategory category) {
            super.category(category);
            return this;
        }

        @Override
        public EnumRuleBuilder<E> codec(Codec<E> codec) {
            return this;
        }

        @Override
        public EnumRuleBuilder<E> argumentType(ArgumentType<E> argumentType) {
            return this;
        }

        @Override
        public EnumRuleBuilder<E> commandResultSupplier(ToIntFunction<E> commandResultSupplier) {
            return this;
        }

        @Override
        public EnumRuleBuilder<E> requiredFeatures(FeatureFlagSet requiredFeatures) {
            return this;
        }

        @SafeVarargs
        public final EnumRuleBuilder<E> supportedValues(E... supportedValues) {
            return this;
        }
    }
}
