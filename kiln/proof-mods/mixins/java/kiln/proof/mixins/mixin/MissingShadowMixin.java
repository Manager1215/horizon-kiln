package kiln.proof.mixins.mixin;

import kiln.proof.mixins.SlotTag;
import net.minecraft.world.inventory.Slot;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * A shadow of a field Kiln's stand-in hasn't: as Mixin, the mixin is left out (its interface too). Kiln adds it; a
 * static logger it adds has a logger, as the game's classes' LOGGER (D-247).
 */
@Mixin(Slot.class)
public abstract class MissingShadowMixin implements SlotTag {
    @Shadow
    private int noSuchField;

    @Shadow
    @Final
    private static Logger LOGGER;

    @Override
    public int kiln$tag() {
        return noSuchField;
    }

    @Override
    public boolean kiln$logs() {
        return LOGGER != null;
    }
}
