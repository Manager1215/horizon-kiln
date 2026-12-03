// What kiln/tests/toasts.rs checks (D-337): the toasts a mod draws itself, as vanilla's manager draws them (queued, five
// slots, slid in from the right, slid out), advancement toasts given to the client's toasts by ClientAdvancements (none
// for the first rows of a world), and the frame's HUD through Gui.extractRenderState with the toasts after the HUD.
// One line per check, "ok <what>" or "WRONG <what>: <got>".
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.multiplayer.ClientAdvancements;

public class Toasts {
    static int checks;

    static void check(String what, Object got, Object expected) {
        checks++;
        System.out.println((String.valueOf(got).equals(String.valueOf(expected)) ? "ok " : "WRONG ") + what + ": " + got);
    }

    /** A mod's toast: a fill of its size, shown until told to hide. */
    static class Own implements Toast {
        final int height;
        Visibility wanted = Visibility.SHOW;
        long seenFor = -1;

        Own(int height) {
            this.height = height;
        }

        public Visibility getWantedVisibility() {
            return wanted;
        }

        public void update(ToastManager manager, long fullyVisibleForMs) {
            seenFor = fullyVisibleForMs;
        }

        public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long fullyVisibleForMs) {
            graphics.fill(0, 0, width(), height(), 0xFF112233);
        }

        public int height() {
            return height;
        }
    }

    /** A manager that takes advancement toasts over, as Advancement Plaques' wrapper does. */
    static class Taking extends ToastManager {
        final java.util.List<String> taken = new java.util.ArrayList<>();

        Taking() {
            super(Minecraft.getInstance(), null);
        }

        @Override
        public void addToast(Toast toast) {
            if (toast instanceof AdvancementToast a) {
                taken.add(a.advancement.id().toString());
            } else {
                super.addToast(toast);
            }
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics) {
            super.extractRenderState(graphics);
            graphics.fill(1, 2, 3, 4, 0xFFFFFFFF);
        }
    }

    static String frame(ToastManager manager) {
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(320, 240);
        manager.update();
        manager.extractRenderState(graphics);
        return String.join(" | ", graphics.kiln$ops());
    }

    static String[] row(String id, String granted, String flags) {
        return new String[] {id, "", "[[\"done\"]]", granted, "minecraft:stone", "{\"text\":\"T\"}", "T",
                "{\"text\":\"D\"}", "D", "task", "", flags};
    }

    /** An {@code advt} line (D-333): the command, then each row's field count and its fields. */
    static String[] tree(String[]... rows) {
        java.util.List<String> line = new java.util.ArrayList<>(java.util.List.of("advt"));
        for (String[] r : rows) {
            line.add(Integer.toString(r.length));
            line.addAll(java.util.List.of(r));
        }
        return line.toArray(String[]::new);
    }

    public static void main(String[] args) throws Exception {
        // Host.main isn't running, so Kiln's log goes nowhere.
        java.lang.reflect.Field hostOut = Class.forName("kiln.Host").getDeclaredField("out");
        hostOut.setAccessible(true);
        hostOut.set(null, new java.io.PrintStream(new java.io.ByteArrayOutputStream(), true,
                java.nio.charset.StandardCharsets.UTF_8));
        ToastManager manager = new ToastManager();
        Own first = new Own(32);
        manager.addToast(first);
        check("a mod's toast waits for the frame", manager.visibleToasts.size(), 0);
        // Just come: none of it slid in yet, so it is drawn at the right edge.
        check("it comes in from the right edge", frame(manager), "f 320 0 160 32 4279312947");
        check("it takes a slot", manager.freeSlotCount(), 4);
        // Its slide starts with the next frame, as vanilla's.
        frame(manager);
        Thread.sleep(700);
        check("slid in, it is drawn its width from the edge", frame(manager), "f 160 0 160 32 4279312947");
        check("it heard how long it was shown", first.seenFor >= 600 && first.seenFor < 5000, true);
        // A toast two slots tall goes below the first; five slots in all, so a third waits.
        Own tall = new Own(64);
        Own third = new Own(32);
        Own fourth = new Own(64);
        manager.addToast(tall);
        manager.addToast(third);
        manager.addToast(fourth);
        frame(manager);
        check("two slots for a tall one, five in all", manager.visibleToasts.size() + " " + manager.freeSlotCount(), "3 1");
        check("found by its type and token", manager.getToast(Own.class, Toast.NO_TOKEN) == first, true);
        // The tall one hides: it slides out, then its slots go, and the waiting one takes the two freed slots.
        tall.wanted = Toast.Visibility.HIDE;
        frame(manager);
        Thread.sleep(700);
        String out = frame(manager);
        check("slid out, it is gone and the waiting one came", manager.visibleToasts.size() + " " + manager.freeSlotCount(),
                "3 1");
        check("the waiting one in the freed slots", out.contains("f 320 32 160 64"), true);
        manager.clear();
        check("cleared", manager.visibleToasts.size() + " " + manager.freeSlotCount(), "0 5");
        // An advancement's toast is the game's: the manager draws none.
        manager.addToast(new AdvancementToast(new net.minecraft.advancements.AdvancementHolder(
                net.minecraft.resources.Identifier.parse("minecraft:story/root"))));
        check("an advancement's toast is the game's", frame(manager) + manager.visibleToasts.size(), "0");
        AdvancementToast timed = new AdvancementToast(null);
        timed.update(manager, 4999);
        check("an advancement's toast shows five seconds", timed.getWantedVisibility(), "SHOW");
        timed.update(manager, 5000);
        check("then hides", timed.getWantedVisibility(), "HIDE");

        // ClientAdvancements: the first rows of a world give no toast; one made later with a toast gives one, one
        // without a toast in its display none.
        Minecraft mc = Minecraft.getInstance();
        Taking taking = new Taking();
        mc.gui.toastManager = taking;
        check("the client's toasts are its field", mc.gui.toastManager() == taking, true);
        ClientAdvancements advancements = new ClientAdvancements();
        advancements.kiln$tree(tree(row("minecraft:story/root", "[\"done\"]", "100"),
                row("minecraft:story/mine_stone", "[]", "100"), row("minecraft:story/quiet", "[]", "000")));
        check("none for the first rows", taking.taken, "[]");
        String[] made = tree(row("minecraft:story/root", "[\"done\"]", "100"),
                row("minecraft:story/mine_stone", "[\"done\"]", "100"),
                row("minecraft:story/quiet", "[\"done\"]", "000"));
        advancements.kiln$tree(made);
        check("one made since, with a toast", taking.taken, "[minecraft:story/mine_stone]");
        advancements.kiln$tree(made);
        check("not again", taking.taken.size(), 1);

        // The frame: the HUD, then the toasts the field holds (a mod's manager), on the frame's canvas.
        GuiGraphicsExtractor graphics = new GuiGraphicsExtractor(320, 240);
        mc.gui.kiln$frame(graphics);
        check("the frame draws the field's toasts", graphics.kiln$ops().contains("f 1 2 2 2 4294967295"), true);
        int before = taking.taken.size();
        mc.gui.extractRenderState(net.minecraft.client.DeltaTracker.KILN_FRAME, true, true);
        check("outside a frame it draws nothing and throws nothing", taking.taken.size(), before);
        System.out.println("checks " + checks);
    }
}
