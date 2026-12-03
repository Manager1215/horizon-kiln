import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;

/**
 * Java's half of horizon-gaps' {@code screens} module (D-306), for kiln/tests/game_screens_gap.rs: the inventory's
 * mirror of the game's recipe book button (vanilla's {@code initButton}: present, never drawn, its sprites kept), what
 * Kiln tells the game of it with the button there and once a mod took it away, and the text fields' word rule: none
 * changed by Kiln's own {@code EditBox}, and a mod's rule (here a subclass standing for Better Selection's mixin)
 * found and turned into the game's table. Runs as a source file with kiln-runtime.jar on the class path.
 */
public class GameScreensGap {
    static int failed;

    static void check(boolean ok, String what) {
        System.out.println((ok ? "ok: " : "FAILED: ") + what);
        if (!ok) {
            failed++;
        }
    }

    /** A rule that parts words at '_' too, as Better Selection's does at more places. */
    static final class Underscores extends EditBox {
        Underscores() {
            super(null, 0, 0, 100, 20, Component.empty());
        }

        @Override
        public int getWordPosition(int count, int from, boolean stripSpaces) {
            String v = getValue();
            int at = from;
            for (int i = 0; i < Math.abs(count); i++) {
                if (count > 0) {
                    if (at < v.length() && sep(v.charAt(at))) {
                        at++;
                    } else {
                        while (at < v.length() && !sep(v.charAt(at))) {
                            at++;
                        }
                    }
                    while (at < v.length() && v.charAt(at) == ' ') {
                        at++;
                    }
                } else {
                    while (at > 0 && v.charAt(at - 1) == ' ') {
                        at--;
                    }
                    if (at > 0 && sep(v.charAt(at - 1))) {
                        at--;
                    } else {
                        while (at > 0 && !sep(v.charAt(at - 1))) {
                            at--;
                        }
                    }
                }
            }
            return at;
        }

        static boolean sep(char c) {
            return c == ' ' || c == '_';
        }
    }

    public static void main(String[] args) {
        InventoryScreen inventory = new InventoryScreen(new net.minecraft.client.player.LocalPlayer());
        inventory.init(426, 240);
        ImageButton button = null;
        for (Object w : inventory.children()) {
            if (w instanceof ImageButton b) {
                button = b;
            }
        }
        check(button != null && RecipeBookComponent.RECIPE_BUTTON_SPRITES.equals(button.sprites),
                "the inventory has vanilla's recipe book button, its sprites kept");
        check(button != null && !button.visible && !button.active, "the mirror is never drawn nor clicked");
        check("recipe_book=1".equals(kiln.GameWidgets.state(inventory)), "with it, the game keeps its book");
        // Not Enough Recipe Book: its mixin at addRenderableWidget's head makes the button invisible and inactive.
        InventoryScreen hiding = new InventoryScreen(new net.minecraft.client.player.LocalPlayer()) {
            @Override
            protected <T extends net.minecraft.client.gui.components.events.GuiEventListener
                    & net.minecraft.client.gui.components.Renderable> T addRenderableWidget(T widget) {
                if (widget instanceof ImageButton b && RecipeBookComponent.RECIPE_BUTTON_SPRITES.equals(b.sprites)) {
                    b.visible = false;
                    b.active = false;
                }
                return super.addRenderableWidget(widget);
            }
        };
        hiding.init(426, 240);
        check("recipe_book=0".equals(kiln.GameWidgets.state(hiding)), "hidden by a mod as it is added, the game's goes");
        // A mod takes it away (a mod's AFTER_INIT may remove it).
        inventory.children().removeIf(w -> w instanceof ImageButton);
        check("recipe_book=0".equals(kiln.GameWidgets.state(inventory)), "without it, the game's goes too");
        check(kiln.GameWidgets.state(new net.minecraft.client.gui.screens.TitleScreen()) == null,
                "a screen without the game's widgets says nothing");

        EditBox plain = new EditBox(null, 0, 0, 100, 20, Component.empty());
        check(!kiln.Words.differs(plain), "Kiln's own EditBox has vanilla's rule");
        plain.setMaxLength(100);
        plain.setValue("ab  cd");
        check(plain.getWordPosition(-1, 6, true) == 4 && plain.getWordPosition(1, 0, true) == 4
                && plain.getWordPosition(1, 0, false) == 2, "vanilla's getWordPosition, spaces skipped or not");
        EditBox mod = new Underscores();
        check(kiln.Words.differs(mod), "a mod's rule is found");
        String[] table = kiln.Words.tableOf(mod, "abc_def");
        check(table != null && table[0].equals("0,0,0,0,3,4,4,4") && table[1].equals("3,3,3,4,7,7,7,7"),
                "its table for the game: " + (table == null ? "none" : table[0] + " / " + table[1]));
        check(kiln.Words.tableOf(mod, "a😀b") == null, "a text beyond one Java char a character: none");

        // Mouse Tweaks' wheel over 10 stone in the inventory's first slot (menu slot 9): a right click picks up half,
        // one goes into the crafting grid's first cell (menu slot 1, the other inventory), a left click puts the rest
        // back. Each click is predicted on the mirror at once, as vanilla's client does (it reads the cursor after it).
        net.minecraft.client.player.LocalPlayer player = new net.minecraft.client.player.LocalPlayer();
        net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> items = net.minecraft.core.NonNullList
                .withSize(net.minecraft.world.entity.player.Inventory.INVENTORY_SIZE, net.minecraft.world.item.ItemStack.EMPTY);
        net.minecraft.world.item.Item stone = net.minecraft.world.item.Item.kiln$byId("minecraft:stone");
        items.set(9, new net.minecraft.world.item.ItemStack(stone, 10));
        player.getInventory().kiln$set(items, 0);
        net.minecraft.world.inventory.AbstractContainerMenu menu = player.containerMenu;
        net.minecraft.world.inventory.ContainerInput pickup = net.minecraft.world.inventory.ContainerInput.PICKUP;
        menu.clicked(9, 1, pickup, player);
        check(menu.getCarried().getCount() == 5 && menu.getSlot(9).getItem().getCount() == 5,
                "a right click picks up half at once: " + menu.getCarried().getCount());
        menu.clicked(1, 1, pickup, player);
        check(menu.getCarried().getCount() == 4 && menu.getSlot(1).getItem().getCount() == 1,
                "a right click on an empty slot puts one there");
        menu.clicked(9, 0, pickup, player);
        check(menu.getCarried().isEmpty() && menu.getSlot(9).getItem().getCount() == 9,
                "a left click puts the rest back: the wheel moved one");
        menu.clicked(1, 0, pickup, player);
        menu.clicked(9, 0, pickup, player);
        check(menu.getCarried().isEmpty() && menu.getSlot(9).getItem().getCount() == 10 && menu.getSlot(1).getItem().isEmpty(),
                "a left click on the same item stacks it");
        menu.clicked(9, 0, pickup, player);
        menu.clicked(-999, 1, pickup, player);
        check(menu.getCarried().getCount() == 9, "a right click outside throws one");
        System.out.println(failed == 0 ? "all checks passed" : failed + " checks failed");
        System.exit(failed == 0 ? 0 : 1);
    }
}
