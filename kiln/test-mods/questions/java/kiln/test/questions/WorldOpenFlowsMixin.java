package kiln.test.questions;

import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** As Yeetus Experimentus': an experimental world opens with no backup question. */
@Mixin(WorldOpenFlows.class)
public class WorldOpenFlowsMixin {
    @ModifyVariable(method = "openWorldCheckWorldStemCompatibility", at = @At("STORE"), name = "unstable")
    private boolean kiln$stable(boolean unstable) {
        return false;
    }
}
