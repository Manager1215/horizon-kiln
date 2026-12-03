package net.minecraft.world.item.enchantment;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.Object2IntLinkedOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;

/**
 * Kiln's stand-in for {@code ItemEnchantments}: a stack's enchantments ({@code minecraft:enchantments}, an enchanted
 * book's {@code minecraft:stored_enchantments}) and their levels, as the game saves them ({@code {"minecraft:sharpness":
 * 5}}). An id Kiln doesn't know as one of the game's enchantments (kiln.GameEnchantments) is left out.
 */
public class ItemEnchantments implements net.minecraft.world.item.component.TooltipProvider {
    public static final ItemEnchantments EMPTY = new ItemEnchantments(new Object2IntLinkedOpenHashMap<>());
    public static final Codec<ItemEnchantments> CODEC = Codec.unboundedMap(Codec.STRING, Codec.INT).xmap(
            map -> {
                Object2IntLinkedOpenHashMap<Holder<Enchantment>> levels = new Object2IntLinkedOpenHashMap<>();
                map.forEach((id, level) -> {
                    Holder<Enchantment> holder = kiln.GameEnchantments.holder(id);
                    if (holder != null && level > 0) {
                        levels.put(holder, Math.min(level, Enchantment.MAX_LEVEL));
                    }
                });
                return levels.isEmpty() ? EMPTY : new ItemEnchantments(levels);
            },
            enchantments -> {
                Map<String, Integer> out = new LinkedHashMap<>();
                enchantments.ordered.forEach((holder, level) ->
                        holder.unwrapKey().ifPresent(k -> out.put(k.identifier().toString(), level)));
                return out;
            });

    /** The game's field (Advanced Loot Info reads it, D-341); in their order. */
    final it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap<Holder<Enchantment>> enchantments;
    private final Object2IntLinkedOpenHashMap<Holder<Enchantment>> ordered;

    ItemEnchantments(Object2IntLinkedOpenHashMap<Holder<Enchantment>> enchantments) {
        this.ordered = enchantments;
        this.enchantments = new it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap<>(enchantments);
    }

    /** The game's: the enchantments of {@code enchantments}, in their order. */
    public ItemEnchantments(it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap<Holder<Enchantment>> enchantments) {
        this(new Object2IntLinkedOpenHashMap<>(enchantments));
    }

    protected ItemEnchantments() {
        this(new Object2IntLinkedOpenHashMap<>());
    }

    public int getLevel(Holder<Enchantment> enchantment) {
        return ordered.getInt(enchantment);
    }

    public Set<Holder<Enchantment>> keySet() {
        return java.util.Collections.unmodifiableSet(ordered.keySet());
    }

    public Set<Object2IntMap.Entry<Holder<Enchantment>>> entrySet() {
        return java.util.Collections.unmodifiableSet(ordered.object2IntEntrySet());
    }

    public int size() {
        return ordered.size();
    }

    public boolean isEmpty() {
        return ordered.isEmpty();
    }

    /**
     * The tooltip's lines, the ordered enchantments first (the game's tag {@code minecraft:tooltip_order}), then the
     * others. Its locals are the game's, in the game's order (D-281): a mod's Mixin captures them after each line
     * (Enchantment Descriptions adds each enchantment's description there).
     */
    @Override
    public void addToTooltip(net.minecraft.world.item.Item.TooltipContext context, Consumer<Component> lines,
            net.minecraft.world.item.TooltipFlag flag, net.minecraft.core.component.DataComponentGetter components) {
        net.minecraft.core.HolderLookup.Provider registries = context == null ? null : context.registries();
        net.minecraft.core.HolderSet<Enchantment> order = net.minecraft.core.HolderSet.direct(kiln.GameEnchantments.tooltipOrder());
        for (Holder<Enchantment> holder : order) {
            int level = kiln$level(holder);
            if (level > 0) {
                lines.accept(kiln.ItemTooltips.own(Enchantment.getFullname(kiln$held(holder), level)));
            }
        }
        // The game's iterator type, an ObjectIterator (its map's): a Mixin capturing the locals wants it so
        // (Enchantment Descriptions'), not the linked map's bidirectional one.
        it.unimi.dsi.fastutil.objects.ObjectIterator<Object2IntMap.Entry<Holder<Enchantment>>> entries =
                ordered.object2IntEntrySet().iterator();
        while (entries.hasNext()) {
            Object2IntMap.Entry<Holder<Enchantment>> entry = entries.next();
            Holder<Enchantment> holder = entry.getKey();
            if (!kiln$ordered(holder)) {
                lines.accept(kiln.ItemTooltips.own(Enchantment.getFullname(holder, entry.getIntValue())));
            }
        }
    }

    /** The level of the enchantment {@code holder} names (by its key: the tag's holder and the item's may differ). */
    private int kiln$level(Holder<Enchantment> holder) {
        Holder<Enchantment> held = kiln$held(holder);
        return held == null ? 0 : ordered.getInt(held);
    }

    /** The item's holder of the enchantment {@code holder} names; null when the item hasn't it. */
    private Holder<Enchantment> kiln$held(Holder<Enchantment> holder) {
        String key = kiln.GameEnchantments.key(holder);
        for (Holder<Enchantment> held : ordered.keySet()) {
            if (held.equals(holder) || kiln.GameEnchantments.key(held).equals(key)) {
                return held;
            }
        }
        return null;
    }

    private static boolean kiln$ordered(Holder<Enchantment> holder) {
        String key = kiln.GameEnchantments.key(holder);
        for (Holder<Enchantment> ordered : kiln.GameEnchantments.tooltipOrder()) {
            if (ordered.equals(holder) || kiln.GameEnchantments.key(ordered).equals(key)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ItemEnchantments other && ordered.equals(other.ordered);
    }

    @Override
    public int hashCode() {
        return ordered.hashCode();
    }

    @Override
    public String toString() {
        return "ItemEnchantments{" + ordered + "}";
    }

    /** Enchantments being changed, made into an {@link ItemEnchantments} with {@link #toImmutable}. */
    public static class Mutable {
        private final Object2IntLinkedOpenHashMap<Holder<Enchantment>> enchantments;

        public Mutable(ItemEnchantments from) {
            enchantments = new Object2IntLinkedOpenHashMap<>(from.ordered);
        }

        protected Mutable() {
            this(EMPTY);
        }

        public void set(Holder<Enchantment> enchantment, int level) {
            if (level <= 0) {
                enchantments.removeInt(enchantment);
            } else {
                enchantments.put(enchantment, Math.min(level, Enchantment.MAX_LEVEL));
            }
        }

        public void upgrade(Holder<Enchantment> enchantment, int level) {
            if (level > 0) {
                enchantments.merge(enchantment, Math.min(level, Enchantment.MAX_LEVEL), Integer::max);
            }
        }

        public void removeIf(Predicate<Holder<Enchantment>> predicate) {
            enchantments.keySet().removeIf(predicate);
        }

        public int getLevel(Holder<Enchantment> enchantment) {
            return enchantments.getOrDefault(enchantment, 0);
        }

        public Set<Holder<Enchantment>> keySet() {
            return enchantments.keySet();
        }

        public ItemEnchantments toImmutable() {
            return enchantments.isEmpty() ? EMPTY : new ItemEnchantments(new Object2IntLinkedOpenHashMap<>(enchantments));
        }
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.world.item.enchantment.ItemEnchantments> STREAM_CODEC = kiln.Constants.streamCodec("net.minecraft.world.item.enchantment.ItemEnchantments.STREAM_CODEC");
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
