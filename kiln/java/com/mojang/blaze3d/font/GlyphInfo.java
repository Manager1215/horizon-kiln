package com.mojang.blaze3d.font;

/** Kiln's stand-in for {@code GlyphInfo}: how far a character moves the pen, bold or not (D-324). */
public interface GlyphInfo {
    float getAdvance();

    /** The pixels bold adds: one, as the game's font. */
    default float getBoldOffset() {
        return 1.0F;
    }

    default float getShadowOffset() {
        return 1.0F;
    }

    default float getAdvance(boolean bold) {
        return getAdvance() + (bold ? getBoldOffset() : 0.0F);
    }

    static GlyphInfo simple(float advance) {
        return () -> advance;
    }
}
