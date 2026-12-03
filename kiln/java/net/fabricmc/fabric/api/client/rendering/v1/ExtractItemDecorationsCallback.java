package net.fabricmc.fabric.api.client.rendering.v1;

import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/**
 * Kiln's stand-in for Fabric's {@code ExtractItemDecorationsCallback}: what a mod draws over an item in a slot (a bar,
 * a count). Horizon draws the slots itself, so Kiln never fires it; it takes its listeners, so a library that
 * registers one for every mod on it (Puzzles Lib) starts (D-235).
 */
@FunctionalInterface
public interface ExtractItemDecorationsCallback {
    Event<ExtractItemDecorationsCallback> EVENT = kiln.Constants.event(ExtractItemDecorationsCallback.class);

    void onExtractItemDecorations(GuiGraphicsExtractor graphics, Font font, ItemStack stack, int x, int y);
}
