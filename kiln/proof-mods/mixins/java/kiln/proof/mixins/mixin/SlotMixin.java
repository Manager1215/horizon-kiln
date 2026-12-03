package kiln.proof.mixins.mixin;

import kiln.proof.mixins.ProofMixins;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A void method's HEAD, with the target's arguments, cancelled; an anonymous class in the handler (Mixin copies it next
 * to the stand-in as {@code Slot$Anonymous$...}, a class with no file, as C2ME's are).
 */
@Mixin(Slot.class)
public class SlotMixin {
    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private void kiln$frozen(ItemStack stack, CallbackInfo ci) {
        if (ProofMixins.frozen) {
            Runnable counted = new Runnable() {
                @Override
                public void run() {
                    ProofMixins.innerRuns++;
                }
            };
            counted.run();
            ProofMixins.refused++;
            ci.cancel();
        }
    }
}
