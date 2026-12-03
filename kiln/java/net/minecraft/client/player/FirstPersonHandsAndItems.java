package net.minecraft.client.player;

import net.minecraft.world.item.ItemStack;

/**
 * Kiln's stand-in for {@code FirstPersonHandsAndItems}: the hands and the items they show in first person, their
 * heights rising and falling as the game ticks them. Horizon draws its own hands; Kiln ticks this once a tick for the
 * mods' mixins in {@link #tick} and tells Horizon which hands they keep up while the player paddles a boat (Boat Item
 * View, D-304).
 */
public class FirstPersonHandsAndItems {
    public ItemStack mainHandItem = ItemStack.EMPTY;
    public ItemStack offHandItem = ItemStack.EMPTY;
    public float mainHandHeight;
    public float offHandHeight;
    private float oMainHandHeight;
    private float oOffHandHeight;

    public FirstPersonHandsAndItems() {}

    /** A tick, as vanilla's: the items shown follow the held ones, the hands drop while busy (rowing). */
    public void tick(LocalPlayer player) {
        oMainHandHeight = mainHandHeight;
        oOffHandHeight = offHandHeight;
        ItemStack nextMainHand = player.getMainHandItem();
        ItemStack nextOffHand = player.getOffhandItem();
        if (ItemStack.matches(mainHandItem, nextMainHand)) {
            mainHandItem = nextMainHand;
        }
        if (ItemStack.matches(offHandItem, nextOffHand)) {
            offHandItem = nextOffHand;
        }
        if (player.isHandsBusy()) {
            mainHandHeight = Math.clamp(mainHandHeight - 0.4F, 0.0F, 1.0F);
            offHandHeight = Math.clamp(offHandHeight - 0.4F, 0.0F, 1.0F);
        } else {
            float mainTarget = mainHandItem != nextMainHand ? 0.0F : 1.0F;
            float offTarget = offHandItem != nextOffHand ? 0.0F : 1.0F;
            mainHandHeight += Math.clamp(mainTarget - mainHandHeight, -0.4F, 0.4F);
            offHandHeight += Math.clamp(offTarget - offHandHeight, -0.4F, 0.4F);
        }
        if (mainHandHeight < 0.1F) {
            mainHandItem = nextMainHand;
        }
        if (offHandHeight < 0.1F) {
            offHandItem = nextOffHand;
        }
    }

    /**
     * Kiln's own: a tick, and the hands the mods' mixins kept up though the player paddles a boat (vanilla drops both):
     * {@code main}, {@code off}, both joined by {@code ,}, or {@code -}.
     */
    public String kiln$tick(LocalPlayer player) {
        tick(player);
        if (!player.isHandsBusy()) {
            return "-";
        }
        java.util.List<String> up = new java.util.ArrayList<>();
        if (mainHandHeight >= 0.99F) {
            up.add("main");
        }
        if (offHandHeight >= 0.99F) {
            up.add("off");
        }
        return up.isEmpty() ? "-" : String.join(",", up);
    }

    public void itemUsed(net.minecraft.world.InteractionHand hand) {
        if (hand == net.minecraft.world.InteractionHand.MAIN_HAND) {
            mainHandHeight = 0.0F;
        } else {
            offHandHeight = 0.0F;
        }
    }

    /** What Horizon draws itself: nothing here. */
    public void extractRenderState(LocalPlayer player, float partialTicks,
            net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState state) {}
}
