package kiln.proof.mixins.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An @Inject at the TAIL of a method Kiln's stand-in hasn't, capturing the game method's locals with MixinExtras'
 * @Local, by name and by type (D-350, as Litematica's at GameRenderer.extractCamera): Kiln adds the method with those
 * locals, Mixin's view of the class learns of it, and the injection goes in (Slot patched with every other mixin).
 */
@Mixin(Slot.class)
public abstract class AddedLocalsMixin {
    @Inject(method = "extractAddedTail", at = @At("TAIL"))
    private void kiln$tail(int index, CallbackInfo ci, @Local(name = "state") String state, @Local long time) {
    }
}
