package net.minecraft.world.level.storage.loot;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

/** Kiln's stand-in for {@code LootPool}: how many rolls, and the entries each roll picks from. */
public class LootPool {
    /** The game's fields, as a recipe viewer reads them (JER, Advanced Loot Info: their access wideners, D-341). */
    public final Holder<ContextIntProvider> rolls;
    public final List<LootPoolEntryContainer> entries;
    /** Kiln keeps no pool condition or function: the game's tables are rolled by Horizon. */
    public java.util.Optional<net.minecraft.core.Holder<net.minecraft.world.level.storage.loot.predicates.LootItemCondition>> condition = java.util.Optional.empty();
    public java.util.Optional<net.minecraft.core.Holder<net.minecraft.world.level.storage.loot.functions.LootItemFunction>> modifier = java.util.Optional.empty();
    public net.minecraft.core.Holder<net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider> bonusRolls =
            Holder.direct(new net.minecraft.world.level.storage.loot.providers.number.floats.ConstantValue(0));

    private LootPool(Holder<ContextIntProvider> rolls, List<LootPoolEntryContainer> entries) {
        this.rolls = rolls;
        this.entries = List.copyOf(entries);
    }

    /**
     * The game's (D-328: BCLib makes pools by it, through an invoker): its entries and rolls, with its condition,
     * function and bonus rolls kept for a reader (D-341), though Kiln's pools roll without them.
     */
    private LootPool(List<LootPoolEntryContainer> entries,
            java.util.Optional<Holder<net.minecraft.world.level.storage.loot.predicates.LootItemCondition>> condition,
            java.util.Optional<Holder<net.minecraft.world.level.storage.loot.functions.LootItemFunction>> modifier,
            Holder<ContextIntProvider> rolls,
            Holder<net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider> bonusRolls) {
        this(rolls, entries);
        this.condition = condition;
        this.modifier = modifier;
        this.bonusRolls = bonusRolls;
    }

    public static Builder lootPool() {
        return new Builder();
    }

    /** Kiln's own: a builder holding this pool's rolls and entries (Fabric's {@code modifyPools}, {@code copyOf}). */
    public static Builder kiln$builder(LootPool pool) {
        Builder builder = new Builder();
        builder.rolls = pool.rolls;
        builder.entries.addAll(pool.entries);
        return builder;
    }

    /** Kiln's own. */
    public ContextIntProvider kiln$rolls() {
        return rolls.value();
    }

    /** Kiln's own. */
    public List<LootPoolEntryContainer> kiln$entries() {
        return entries;
    }

    public static class Builder implements net.minecraft.world.level.storage.loot.functions.FunctionUserBuilder<Builder>,
            net.minecraft.world.level.storage.loot.predicates.ConditionUserBuilder<Builder> {
        private Holder<ContextIntProvider> rolls = ContextIntProviders.exactly(1);
        private final List<LootPoolEntryContainer> entries = new ArrayList<>();

        public Builder setRolls(Holder<ContextIntProvider> rolls) {
            this.rolls = rolls;
            return this;
        }

        public Builder add(LootPoolEntryContainer.Builder<?> entry) {
            return add(entry.build());
        }

        /** Fabric's {@code FabricLootPoolBuilder} adds this one to vanilla's builder. */
        public Builder add(LootPoolEntryContainer entry) {
            entries.add(entry);
            return this;
        }

        /** Fabric's {@code FabricLootPoolBuilder}. */
        public Builder with(LootPoolEntryContainer entry) {
            return add(entry);
        }

        /** Fabric's. */
        public Builder with(Collection<? extends LootPoolEntryContainer> entries) {
            this.entries.addAll(entries);
            return this;
        }

        /** Fabric's: a condition on the pool, taken and left out (Kiln writes none). */
        public Builder conditionally(net.minecraft.world.level.storage.loot.predicates.LootItemCondition condition) {
            return this;
        }

        /** Fabric's. */
        public Builder conditionally(
                Collection<? extends net.minecraft.world.level.storage.loot.predicates.LootItemCondition> conditions) {
            return this;
        }

        /** The game's: a condition on the pool, taken and left out (Friends and Foes). */
        public Builder when(net.minecraft.world.level.storage.loot.predicates.LootItemCondition condition) {
            return this;
        }

        /** Fabric's: a function on the pool, taken and left out. */
        public Builder apply(net.minecraft.world.level.storage.loot.functions.LootItemFunction function) {
            return this;
        }

        /** Fabric's. */
        public Builder apply(
                Collection<? extends net.minecraft.world.level.storage.loot.functions.LootItemFunction> functions) {
            return this;
        }

        public Builder unwrap() {
            return this;
        }

        public LootPool build() {
            return new LootPool(rolls, entries);
        }
        // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
        // End of what tools/kiln-stubs.py generated.
        // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
        public net.minecraft.world.level.storage.loot.LootPool.Builder setBonusRolls(net.minecraft.core.Holder<net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider> p0) { kiln.Missing.called("net.minecraft.world.level.storage.loot.LootPool.Builder.setBonusRolls"); return this; }
        public net.minecraft.world.level.storage.loot.LootPool.Builder when(net.minecraft.core.Holder<net.minecraft.world.level.storage.loot.predicates.LootItemCondition> p0) { kiln.Missing.called("net.minecraft.world.level.storage.loot.LootPool.Builder.when"); return this; }
        public net.minecraft.world.level.storage.loot.LootPool.Builder apply(net.minecraft.core.Holder<net.minecraft.world.level.storage.loot.functions.LootItemFunction> p0) { kiln.Missing.called("net.minecraft.world.level.storage.loot.LootPool.Builder.apply"); return this; }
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
        public com.google.common.collect.ImmutableList.Builder<net.minecraft.core.Holder<net.minecraft.world.level.storage.loot.predicates.LootItemCondition>> conditions;
        public com.google.common.collect.ImmutableList.Builder<net.minecraft.core.Holder<net.minecraft.world.level.storage.loot.functions.LootItemFunction>> functions;
        public net.minecraft.core.Holder<net.minecraft.world.level.storage.loot.providers.number.floats.ContextFloatProvider> bonusRolls;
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
    }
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
    public static final com.mojang.serialization.Codec<net.minecraft.world.level.storage.loot.LootPool> CODEC = kiln.Constants.codec("net.minecraft.world.level.storage.loot.LootPool.CODEC");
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
}
