package kiln;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;

/**
 * The game's own widgets of its screens, as Java's mirror of the open one keeps them after the mods' mixins and
 * events (D-306): a widget a mod took away from vanilla's screen leaves the game's too, through horizon-gaps' {@code
 * screens} module ({@code owidgets <name>=0|1}). The recipe book first: its button, which {@code
 * AbstractRecipeBookScreen.init} adds as vanilla's does and Not Enough Recipe Book hides.
 */
public final class GameWidgets {
    /** What was said last. */
    private static String sent = "recipe_book=1";

    private GameWidgets() {}

    /** What screen {@code screen} kept of the game's widgets ({@code recipe_book=0|1}); null for a screen without them. */
    public static String state(Screen screen) {
        if (!(screen instanceof AbstractRecipeBookScreen<?> book)) {
            return null;
        }
        return book.kiln$recipeButtonShown() ? "recipe_book=1" : "recipe_book=0";
    }

    /** After the open screen was made and drawn: what it kept of the game's widgets, when that changed. */
    static void report(Screen screen) {
        String now = state(screen);
        if (now == null || now.equals(sent)) {
            return;
        }
        sent = now;
        boolean book = now.endsWith("=1");
        Native.log(book ? "the recipe book is back on the game's screens"
                : "a mod took the recipe book away from vanilla's screen: the game's goes too (D-306)");
        Host.send("owidgets", now);
    }
}
