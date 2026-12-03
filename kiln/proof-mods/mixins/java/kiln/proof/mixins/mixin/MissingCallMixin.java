package kiln.proof.mixins.mixin;

import kiln.proof.mixins.SlotDuck;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An @Inject at a call the stand-in's code doesn't make (the game's does): Mixin finds no point, which its config
 * requires; Kiln leaves out that handler alone and keeps the mixin's other members (D-331).
 */
@Mixin(Slot.class)
public abstract class MissingCallMixin implements SlotDuck {
    @Override
    public int kiln$neverInjected() {
        return 1;
    }

    @Inject(method = "setChanged", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/Slot;getNoSuchCall()Z"))
    private void kiln$never(CallbackInfo ci) {}
}
