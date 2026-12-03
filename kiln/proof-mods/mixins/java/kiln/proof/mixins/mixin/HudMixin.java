package kiln.proof.mixins.mixin;

import kiln.proof.mixins.Moments;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The HUD drawn and ticked, as the HUD mods inject into it, with the game's own fields they shadow. */
@Mixin(Hud.class)
public abstract class HudMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private int tickCount;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void kiln$draws(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        Moments.saw("Hud HEAD" + (minecraft == Minecraft.getInstance() ? "" : " without the client"));
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void kiln$drew(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        Moments.saw("Hud TAIL");
    }

    /** A vanilla layer of the HUD's, inside the hotbar's group (D-100). */
    @Inject(method = "extractItemHotbar", at = @At("HEAD"))
    private void kiln$hotbar(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        Moments.saw("Hotbar HEAD");
    }

    /**
     * A vanilla layer a mod hides (a crosshair mod's): Horizon hides its crosshair (D-145). Not in a try of a mod that
     * draws the crosshair itself (KILN_PROOF_CROSSHAIR=keep: Dynamic Crosshair's mixins are in the same method, D-358).
     */
    @Inject(method = "extractCrosshair", at = @At("HEAD"), cancellable = true)
    private void kiln$noCrosshair(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) {
        if (!KEEP_CROSSHAIR) {
            ci.cancel();
        }
    }

    private static final boolean KEEP_CROSSHAIR = "keep".equals(System.getenv("KILN_PROOF_CROSSHAIR"));

    /** A static one, inside the player's bars. */
    @Inject(method = "extractArmor", at = @At("HEAD"))
    private static void kiln$armor(GuiGraphicsExtractor graphics, net.minecraft.world.entity.player.Player player,
            int a, int b, int c, int d, CallbackInfo ci) {
        Moments.saw("Armor HEAD");
    }

    /** The food bar where the game puts it: AppleSkin draws its previews from these (top, right). */
    @Inject(method = "extractFood", at = @At("HEAD"))
    private void kiln$food(GuiGraphicsExtractor graphics, net.minecraft.world.entity.player.Player player, int top,
            int right, CallbackInfo ci) {
        Moments.foodPlaced = top == graphics.guiHeight() - 39 && right == graphics.guiWidth() / 2 + 91 && top > 0;
    }

    /** Each hotbar slot, as the game's hotbar draws it. */
    @Inject(method = "extractSlot", at = @At("HEAD"))
    private void kiln$slot(GuiGraphicsExtractor graphics, int x, int y, DeltaTracker delta,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack stack, int seed,
            CallbackInfo ci) {
        Moments.slots++;
    }

    /** Where Item Highlighter and Item Borders draw: at the slot's itemDecorations call (it must be there). */
    @Inject(method = "extractSlot", require = 1, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;itemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V"))
    private void kiln$decorations(GuiGraphicsExtractor graphics, int x, int y, DeltaTracker delta,
            net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack stack, int seed,
            CallbackInfo ci) {
        Moments.decorations++;
    }

    @Inject(method = "tick()V", at = @At("HEAD"))
    private void kiln$ticks(CallbackInfo ci) {
        Moments.saw("Hud.tick HEAD");
        Moments.hudTicks = tickCount + 1;
    }
}
