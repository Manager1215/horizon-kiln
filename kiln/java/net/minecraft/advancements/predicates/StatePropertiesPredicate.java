package net.minecraft.advancements.predicates;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;

/**
 * Kiln's stand-in for {@code StatePropertiesPredicate}: a list of property names, each with the value (or the range of
 * values) a block state must have. Mods build one with {@link Builder} (Athena's connection conditions do, at start),
 * and the game's {@code build} always gives one: an empty builder too.
 */
public record StatePropertiesPredicate(List<StatePropertiesPredicate.PropertyMatcher> properties) {
    public static final com.mojang.serialization.Codec<StatePropertiesPredicate> CODEC = kiln.Constants.codec("net.minecraft.advancements.predicates.StatePropertiesPredicate.CODEC");

    public <S extends StateHolder<?, S>> boolean matches(StateDefinition<?, S> definition, S state) {
        for (PropertyMatcher matcher : properties) {
            if (!matcher.match(definition, state)) {
                return false;
            }
        }
        return true;
    }

    public boolean matches(BlockState state) {
        return matches(state.getBlock().getStateDefinition(), state);
    }

    public static record PropertyMatcher(String name, ValueMatcher valueMatcher) {
        public <S extends StateHolder<?, S>> boolean match(StateDefinition<?, S> definition, S state) {
            Property<?> property = definition.getProperty(name);
            return property != null && valueMatcher.match(state, property);
        }
    }

    interface ValueMatcher {
        <T extends Comparable<T>> boolean match(StateHolder<?, ?> state, Property<T> property);
    }

    public static record ExactMatcher(String value) implements ValueMatcher {
        @Override
        public <T extends Comparable<T>> boolean match(StateHolder<?, ?> state, Property<T> property) {
            Optional<T> wanted = property.getValue(value);
            Optional<T> has = state.getOptionalValue(property);
            return wanted.isPresent() && has.isPresent() && has.get().compareTo(wanted.get()) == 0;
        }
    }

    public static record RangedMatcher(Optional<String> minValue, Optional<String> maxValue) implements ValueMatcher {
        @Override
        public <T extends Comparable<T>> boolean match(StateHolder<?, ?> state, Property<T> property) {
            Optional<T> has = state.getOptionalValue(property);
            if (has.isEmpty()) {
                return false;
            }
            if (minValue.isPresent()) {
                Optional<T> min = property.getValue(minValue.get());
                if (min.isEmpty() || has.get().compareTo(min.get()) < 0) {
                    return false;
                }
            }
            if (maxValue.isPresent()) {
                Optional<T> max = property.getValue(maxValue.get());
                if (max.isEmpty() || has.get().compareTo(max.get()) > 0) {
                    return false;
                }
            }
            return true;
        }
    }

    public static class Builder {
        private final List<PropertyMatcher> matchers = new ArrayList<>();

        protected Builder() {
        }

        public static Builder properties() {
            return new Builder();
        }

        public Builder hasProperty(Property<?> property, String value) {
            matchers.add(new PropertyMatcher(property.getName(), new ExactMatcher(value)));
            return this;
        }

        public Builder hasProperty(Property<Integer> property, int value) {
            return hasProperty(property, Integer.toString(value));
        }

        public Builder hasProperty(Property<Boolean> property, boolean value) {
            return hasProperty(property, Boolean.toString(value));
        }

        public <T extends Comparable<T> & net.minecraft.util.StringRepresentable> Builder hasProperty(Property<T> property, T value) {
            return hasProperty(property, value.getSerializedName());
        }

        public Optional<StatePropertiesPredicate> build() {
            return Optional.of(new StatePropertiesPredicate(List.copyOf(matchers)));
        }
    }
}
