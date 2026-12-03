package net.minecraft.client.gui.components.debug;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Kiln's stand-in for {@code DebugEntryNoop}: a debug screen entry that shows nothing, which a mod registers to have
 * an id of its own on the F3 screen's list (BetterF3's mixin into {@code DebugScreenOverlay} does, in its static
 * initializer, D-264). Horizon's debug screen shows the game's own entries.
 */
public class DebugEntryNoop implements DebugScreenEntry {
    private final boolean allowedWithReducedDebugInfo;

    public DebugEntryNoop() {
        this(false);
    }

    public DebugEntryNoop(boolean allowedWithReducedDebugInfo) {
        this.allowedWithReducedDebugInfo = allowedWithReducedDebugInfo;
    }

    @Override
    public void display(DebugScreenDisplayer displayer, Level level, LevelChunk clientChunk, LevelChunk serverChunk) {}

    public boolean isAllowed(boolean reducedDebugInfo) {
        return allowedWithReducedDebugInfo || !reducedDebugInfo;
    }
}
