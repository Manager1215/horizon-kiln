package kiln.test.questions;

import net.minecraft.client.gui.screens.packs.TransferableSelectionList;
import net.minecraft.server.packs.repository.PackCompatibility;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** As No Resource Pack Warnings': every pack is compatible to the pack screen's rows. */
@Mixin(TransferableSelectionList.PackEntry.class)
public class PackEntryMixin {
    @Redirect(method = "handlePackSelection", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/packs/repository/PackCompatibility;isCompatible()Z"))
    private boolean kiln$selected(PackCompatibility compatibility) {
        return true;
    }

    @Redirect(method = "extractContent", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/packs/repository/PackCompatibility;isCompatible()Z"))
    private boolean kiln$drawn(PackCompatibility compatibility) {
        return true;
    }
}
