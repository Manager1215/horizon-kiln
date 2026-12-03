package net.minecraft.client.multiplayer;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

/**
 * Kiln's stand-in for {@code MultiPlayerGameMode}: the window's player's actions on the world, which Horizon does for
 * the game. Using the item in hand goes to Horizon with the tick's replies (kiln.Back), as the use key would: it casts
 * a fishing rod, eats, throws. A menu's clicks and a creative slot set go to the game too (D-251).
 */
public class MultiPlayerGameMode {
    private final Minecraft minecraft;

    public MultiPlayerGameMode(Minecraft minecraft, ClientPacketListener connection) {
        this.minecraft = minecraft;
    }

    /** Survival and adventure: the player can be hurt, and has experience (the game's GameType checks). */
    public boolean canHurtPlayer() {
        return kiln$mode() == 0 || kiln$mode() == 2;
    }

    public boolean hasExperience() {
        return kiln$mode() == 0 || kiln$mode() == 2;
    }

    public boolean isSpectator() {
        return kiln$mode() == 3;
    }

    /** The window's player's game mode as the game said (survival 0, creative 1, adventure 2, spectator 3). */
    private int kiln$mode() {
        return minecraft != null && minecraft.player != null ? minecraft.player.kiln$gameMode() : 0;
    }

    /**
     * The item in {@code hand} used, as the use key uses it: Horizon uses it with its next tick (the main hand's
     * first, then the off hand's, as the key). What it did comes with the tick after, so the answer is the game's
     * usual one for an item that does something (a success), or a pass for an empty hand or a spectator.
     */
    public InteractionResult useItem(Player player, InteractionHand hand) {
        if (player == null || player.isSpectator() || player.getItemInHand(hand).isEmpty()) {
            return InteractionResult.PASS;
        }
        kiln.Back.act("use_item", hand == InteractionHand.OFF_HAND ? "off" : "main");
        return InteractionResult.SUCCESS;
    }

    public InteractionResult useItemOn(net.minecraft.client.player.LocalPlayer player, InteractionHand hand,
            net.minecraft.world.phys.BlockHitResult hit) {
        kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.useItemOn");
        return InteractionResult.PASS;
    }

    /**
     * A slot of the player's inventory menu ({@code slot} as the menu numbers it: 36 to 44 the hotbar) set to {@code
     * stack} in creative, as the creative screen sets one: Horizon sets the slot and sends it to the server with its
     * next tick (kiln.Back's {@code creative_slot}, D-251). Out of creative the server would refuse it: nothing.
     */
    public void handleCreativeModeItemAdd(net.minecraft.world.item.ItemStack stack, int slot) {
        Player player = minecraft.player;
        if (player == null || !player.isCreative() || slot < 0 || slot > 45) {
            return;
        }
        kiln.Back.act("creative_slot", slot + " " + (stack == null ? "" : stack.kiln$snbt()));
    }

    /**
     * A click on a slot of the open menu ({@code containerId}; {@code slot} as the menu numbers it, -999 outside it).
     * A throw (what the drop key does over a slot) goes to the game at once (D-138); the other clicks go with the
     * tick's replies, in order (kiln.Back's {@code container_input}, D-251): the game predicts each on its menu and
     * sends it to the server as its own clicks. Java's mirror of the open menu predicts the click first, as vanilla's
     * client does (D-306: a mod reads the slots and the cursor after its click, a tick before the game answers).
     */
    public void handleContainerInput(int containerId, int slot, int button,
            net.minecraft.world.inventory.ContainerInput input, Player player) {
        if (input == null) {
            return;
        }
        if (player != null && player.containerMenu != null && player.containerMenu.containerId == containerId
                && !(minecraft.gui.screen() instanceof kiln.ContainerScreens.Other)) {
            player.containerMenu.clicked(slot, button, input, player);
        }
        if (input == net.minecraft.world.inventory.ContainerInput.THROW && slot >= 0) {
            kiln.Native.throwSlot(slot, button);
        } else if (slot >= 0 || slot == -999) {
            kiln.Back.act("container_input", containerId + " " + slot + " " + button + " " + input.name());
        }
    }

    public net.minecraft.world.level.GameType getPlayerMode() {
        Player player = minecraft.player;
        if (player == null) {
            return net.minecraft.world.level.GameType.DEFAULT_MODE;
        }
        return player.isCreative() ? net.minecraft.world.level.GameType.CREATIVE
                : player.isSpectator() ? net.minecraft.world.level.GameType.SPECTATOR
                : net.minecraft.world.level.GameType.SURVIVAL;
    }

    /** Whether a block is being broken: Horizon breaks them, and doesn't say. */
    public boolean isDestroying() {
        return false;
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.client.multiplayer.ClientPacketListener connection;
    public net.minecraft.core.BlockPos destroyBlockPos;
    public float destroyProgress;
    public int destroyDelay;
    public void setLocalMode(net.minecraft.world.level.GameType p0) { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.setLocalMode"); }
    public boolean destroyBlock(net.minecraft.core.BlockPos p0) { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.destroyBlock"); return false; }
    public void stopDestroyBlock() { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.stopDestroyBlock"); }
    public boolean continueDestroyBlock(net.minecraft.core.BlockPos p0, net.minecraft.core.Direction p1) { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.continueDestroyBlock"); return false; }
    public void startPrediction(net.minecraft.client.multiplayer.ClientLevel p0, net.minecraft.client.multiplayer.prediction.PredictiveAction p1) { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.startPrediction"); }
    public boolean sameDestroyTarget(net.minecraft.core.BlockPos p0) { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.sameDestroyTarget"); return false; }
    public void ensureHasSentCarriedItem() { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.ensureHasSentCarriedItem"); }
    public net.minecraft.world.InteractionResult interact(net.minecraft.world.entity.player.Player p0, net.minecraft.world.entity.Entity p1, net.minecraft.world.phys.EntityHitResult p2, net.minecraft.world.InteractionHand p3) { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.interact"); return null; }
    public void handlePlaceRecipe(int p0, net.minecraft.world.item.crafting.display.RecipeDisplayId p1, boolean p2) { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.handlePlaceRecipe"); }
    public void handleInventoryButtonClick(int p0, int p1) { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.handleInventoryButtonClick"); }
    public boolean isServerControlledInventory() { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.isServerControlledInventory"); return false; }
    public net.minecraft.world.level.GameType getPreviousPlayerMode() { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.getPreviousPlayerMode"); return null; }
    /** The game's: the breaking block's stage, -1 while none is broken ({@link #isDestroying}, D-358). */
    public int getDestroyStage() {
        return isDestroying() && destroyProgress > 0.0F ? (int) (destroyProgress * 10.0F) : -1;
    }
    public void handleSlotStateChanged(int p0, int p1, boolean p2) { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.handleSlotStateChanged"); }
    public void dropItem(net.minecraft.client.player.LocalPlayer p0, boolean p1) { kiln.Missing.called("net.minecraft.client.multiplayer.MultiPlayerGameMode.dropItem"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    private boolean isDestroying;
    private net.minecraft.world.level.GameType localPlayerMode;
    // End of what tools/kiln-stubs.py generated.
}
