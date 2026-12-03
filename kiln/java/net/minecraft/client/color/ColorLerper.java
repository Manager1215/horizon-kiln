package net.minecraft.client.color;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;

/**
 * Kiln's stand-in for the game's colour cycle of a rainbow sheep ("jeb_") and of the music notes (D-314): each type
 * steps through its dyes, a step lasting a few ticks, blending one dye's colour into the next. The colours per dye
 * ({@link Type#colorByDye}) are filled, as in the game, because mods read and replace them (Polytone copies the
 * sheep's map when it starts).
 */
public class ColorLerper {
    public ColorLerper() {
    }

    /** The colour of {@code type}'s cycle at {@code time} (in ticks, with the partial tick). */
    public static int getLerpedColor(Type type, float time) {
        int n = type.dyes.length;
        int step = (int) Math.floor(time / type.duration);
        float part = (time % type.duration) / type.duration;
        int from = type.getColor(type.dyes[Math.floorMod(step, n)]);
        int to = type.getColor(type.dyes[Math.floorMod(step + 1, n)]);
        return ARGB.color(Math.round(ARGB.alpha(from) + (ARGB.alpha(to) - ARGB.alpha(from)) * part),
                Math.round(ARGB.red(from) + (ARGB.red(to) - ARGB.red(from)) * part),
                Math.round(ARGB.green(from) + (ARGB.green(to) - ARGB.green(from)) * part),
                Math.round(ARGB.blue(from) + (ARGB.blue(to) - ARGB.blue(from)) * part));
    }

    public static enum Type {
        SHEEP(25, 0.75F),
        MUSIC_NOTE(30, 1.25F);

        /** Each dye's colour in this cycle: its texture colour, darkened or brightened by the type's factor. */
        public Map<DyeColor, Integer> colorByDye;
        final DyeColor[] dyes;
        final int duration;

        Type(int duration, float factor) {
            this.duration = duration;
            this.dyes = DyeColor.values();
            this.colorByDye = new EnumMap<>(DyeColor.class);
            for (DyeColor dye : dyes) {
                colorByDye.put(dye, ARGB.scaleRGB(ARGB.color(255, dye.getTextureDiffuseColor()), factor));
            }
        }

        public int getColor(DyeColor dye) {
            Integer color = colorByDye.get(dye);
            return color == null ? -1 : color;
        }
    }
}
