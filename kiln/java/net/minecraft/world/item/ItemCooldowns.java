package net.minecraft.world.item;

/**
 * Kiln's stand-in for the game's {@code ItemCooldowns}: an item's cooldown by its group (its id), counted in its own
 * ticks as the game's. Horizon keeps the player's real cooldowns and doesn't say them, so a player's has only what Java
 * added (D-358: Dynamic Crosshair asks each tick whether the held item cools down).
 */
public class ItemCooldowns {
    public java.util.Map<net.minecraft.resources.Identifier, CooldownInstance> cooldowns = new java.util.HashMap<>();
    public int tickCount;

    public ItemCooldowns() {
    }

    public boolean isOnCooldown(ItemStack stack) {
        return getCooldownPercent(stack, 0.0F) > 0.0F;
    }

    public float getCooldownPercent(ItemStack stack, float partialTick) {
        CooldownInstance cooldown = stack == null ? null : cooldowns.get(getCooldownGroup(stack));
        if (cooldown == null) {
            return 0.0F;
        }
        float total = cooldown.endTime() - cooldown.startTime();
        float left = cooldown.endTime() - (tickCount + partialTick);
        return total <= 0.0F ? 0.0F : net.minecraft.util.Mth.clamp(left / total, 0.0F, 1.0F);
    }

    public void tick() {
        tickCount++;
        cooldowns.values().removeIf(c -> c.endTime() <= tickCount);
    }

    /** The group an item's cooldown is kept under: its item's id (the game's when no component names another). */
    public net.minecraft.resources.Identifier getCooldownGroup(ItemStack stack) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    public void addCooldown(ItemStack stack, int ticks) {
        addCooldown(getCooldownGroup(stack), ticks);
    }

    public void addCooldown(net.minecraft.resources.Identifier group, int ticks) {
        if (group != null) {
            cooldowns.put(group, new CooldownInstance(tickCount, tickCount + ticks));
        }
    }

    public void removeCooldown(net.minecraft.resources.Identifier group) {
        cooldowns.remove(group);
    }

    public static record CooldownInstance(int startTime, int endTime) {
    }
}
