import com.google.common.collect.ImmutableList;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.SpriteIconButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.tabs.GridLayoutTab;
import net.minecraft.client.gui.components.tabs.MenuTabBar;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The widgets the config libraries (Cloth Config, YACL, MidnightLib, JamLib, ukulib) build their screens from: a tab
 * bar choosing between tabs of widgets, text wrapped to a width, a button with a sprite on it, a text cut to its width.
 * Run as {@code java -cp kiln-runtime.jar ConfigWidgets.java} by kiln/tests/config_widgets.rs, which says what each
 * line means; it exits non-zero on the first check that fails.
 */
public class ConfigWidgets {
    static Method input;
    static Method tickMod;
    static Field drawn;
    static int pressed;

    public static void main(String[] args) throws Exception {
        Field out = Class.forName("kiln.Host").getDeclaredField("out");
        out.setAccessible(true);
        out.set(null, new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
        Class<?> screens = Class.forName("kiln.Screens");
        Method size = screens.getDeclaredMethod("size", int.class, int.class);
        size.setAccessible(true);
        size.invoke(null, 320, 240);
        input = screens.getDeclaredMethod("input", String[].class);
        input.setAccessible(true);
        tickMod = screens.getDeclaredMethod("tickMod");
        tickMod.setAccessible(true);
        drawn = screens.getDeclaredField("drawn");
        drawn.setAccessible(true);

        TabsScreen screen = new TabsScreen();
        Minecraft.getInstance().gui.setScreen(screen);
        List<String> ops = draw();
        check(screen.bar.getTabs().size() == 2, "two tabs: " + screen.bar.getTabs());
        check(screen.manager.getCurrentTab() == screen.first, "the first tab is chosen");
        check(has(ops, "t ", "General"), "the first tab's title drawn: " + ops);
        check(has(ops, "t ", "First tab text"), "the first tab's text drawn: " + ops);
        System.out.println("tabs: two tabs, the first chosen and drawn");

        // The second tab's button: the bar is 320 wide less 2 x 14, two buttons of 146, the second from 160 to 306.
        send("press", "240", "12", "0", "0");
        send("release", "240", "12", "0", "0");
        check(screen.manager.getCurrentTab() == screen.second, "a click on the second tab's button chooses it");
        ops = draw();
        check(!has(ops, "t ", "First tab text"), "the first tab's text is gone: " + ops);
        check(has(ops, "t ", "Second tab text"), "the second tab's text drawn: " + ops);
        System.out.println("tab click: the second tab's widgets replace the first's");

        screen.bar.selectTab(0, false);
        check(screen.manager.getCurrentTab() == screen.first, "selectTab(0) goes back");
        System.out.println("selectTab: back to the first");

        // A text wrapped to 60 pixels is more than one line; the widget is as high as its lines.
        MultiLineTextWidget text = new MultiLineTextWidget(
                Component.literal("one two three four five six seven eight nine ten"), Minecraft.getInstance().font)
                .setMaxWidth(60);
        int lines = text.getHeight() / Minecraft.getInstance().font.lineHeight;
        check(lines > 1, "wrapped to more than a line: " + lines);
        check(text.getWidth() <= 60, "no wider than 60: " + text.getWidth());
        System.out.println("multi-line text: " + lines + " lines in at most 60 pixels");

        // A sprite button: pressing it runs its action; its tooltip is there.
        SpriteIconButton icon = SpriteIconButton.builder(Component.literal("Reset"), b -> pressed++, true)
                .width(20).sprite(Identifier.withDefaultNamespace("icon/reset"), 15, 15).tooltip(Component.literal("Reset it")).build();
        check(icon instanceof Button && icon.getWidth() == 20, "a button 20 wide");
        icon.onPress(new net.minecraft.client.input.KeyEvent(257, 28, 0));
        check(pressed == 1, "pressing runs its action");
        check(icon.getTooltip() != null, "it has its tooltip");
        System.out.println("sprite button: built, pressed, with its tooltip");

        StringWidget label = new StringWidget(Component.literal("a rather long label of a setting"),
                Minecraft.getInstance().font).setMaxWidth(50, StringWidget.TextOverflow.SCROLLING);
        check(label.getWidth() <= 50, "the label is cut to 50: " + label.getWidth());
        System.out.println("string widget: cut to its width");
        System.out.println("all checks passed");
    }

    @SuppressWarnings("unchecked")
    static List<String> draw() throws Exception {
        tickMod.invoke(null);
        return (List<String>) drawn.get(null);
    }

    static void send(String... fields) throws Exception {
        String[] f = new String[fields.length + 1];
        f[0] = "sin";
        System.arraycopy(fields, 0, f, 1, fields.length);
        input.invoke(null, (Object) f);
    }

    static boolean has(List<String> ops, String start, String part) {
        return ops.stream().anyMatch(op -> op.startsWith(start) && op.contains(part));
    }

    static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }

    /** A mod's screen with a tab bar over two tabs, each a grid of one text. */
    static class TabsScreen extends Screen {
        TabManager manager;
        MenuTabBar bar;
        GridLayoutTab first;
        GridLayoutTab second;

        TabsScreen() {
            super(Component.literal("Config"));
        }

        @Override
        protected void init() {
            manager = new TabManager(w -> addRenderableWidget((net.minecraft.client.gui.components.AbstractWidget) w),
                    w -> removeWidget(w));
            first = new GridLayoutTab(Component.literal("General"));
            first.visitChildren(w -> {});
            first.getLayout().visitWidgets(w -> {});
            ((net.minecraft.client.gui.layouts.GridLayout) first.getLayout()).addChild(
                    new StringWidget(Component.literal("First tab text"), font), 0, 0);
            second = new GridLayoutTab(Component.literal("Extra"));
            ((net.minecraft.client.gui.layouts.GridLayout) second.getLayout()).addChild(
                    new StringWidget(Component.literal("Second tab text"), font), 0, 0);
            bar = MenuTabBar.builder(manager, width).addTabs(first, second).build();
            addRenderableWidget(bar);
            bar.arrangeElements(width);
            manager.setTabArea(new ScreenRectangle(0, MenuTabBar.HEIGHT, width, height - MenuTabBar.HEIGHT));
            bar.selectTab(0, false);
        }
    }
}
