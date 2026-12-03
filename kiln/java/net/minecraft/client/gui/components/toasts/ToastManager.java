package net.minecraft.client.gui.components.toasts;

/**
 * Kiln's stand-in for {@code ToastManager}: the toasts in the game's top right corner. A mod's {@link SystemToast} shows
 * as the game's own, and so does an advancement's ({@link AdvancementToast}: the game shows its own). A toast a mod
 * draws itself is drawn as vanilla's manager draws it (D-337): queued, given free slots of the column of five, slid in
 * from the right edge, kept while it wants to show and slid out; {@link net.minecraft.client.gui.Gui} updates and draws
 * the manager with the HUD, each frame, over Horizon's own layers. The toasts' sounds as they slide are not played.
 */
public class ToastManager {
    public static final int SLOT_COUNT = 5;
    private static final long SLIDE_MS = 600L;

    private final net.minecraft.client.Minecraft minecraft;
    /** The toasts shown, each in its place. */
    public final java.util.List<ToastInstance<?>> visibleToasts = new java.util.ArrayList<>();
    private final java.util.BitSet occupiedSlots = new java.util.BitSet(SLOT_COUNT);
    private final java.util.Deque<Toast> queued = new java.util.ArrayDeque<>();

    public ToastManager() {
        this(null, null);
    }

    /** The game's: the toasts of {@code minecraft} (Advancement Plaques' wrapper is one, D-315, D-337). */
    public ToastManager(net.minecraft.client.Minecraft minecraft, net.minecraft.client.Options options) {
        this.minecraft = minecraft;
    }

    /** A toast to show: a system toast or an advancement's goes to the game; a mod's own waits for a free slot. */
    public void addToast(Toast toast) {
        if (toast instanceof SystemToast system) {
            system.kiln$show(false);
        } else if (!(toast instanceof AdvancementToast)) {
            queued.add(toast);
        }
    }

    /** A toast of this type and token still shown or waiting; a system toast Kiln showed. */
    @SuppressWarnings("unchecked")
    public <T extends Toast> T getToast(Class<? extends T> type, Object token) {
        if (SystemToast.class.isAssignableFrom(type)) {
            SystemToast shown = SystemToast.kiln$shown(token);
            return type.isInstance(shown) ? (T) shown : null;
        }
        for (ToastInstance<?> instance : visibleToasts) {
            if (type.isInstance(instance.getToast()) && instance.getToast().getToken().equals(token)) {
                return (T) instance.getToast();
            }
        }
        for (Toast toast : queued) {
            if (type.isInstance(toast) && toast.getToken().equals(token)) {
                return (T) toast;
            }
        }
        return null;
    }

    /** The mods' toasts go away now, shown and waiting (the game's own go when their time is up). */
    public void clear() {
        occupiedSlots.clear();
        visibleToasts.clear();
        queued.clear();
    }

    /** The slots no toast takes. */
    public int freeSlotCount() {
        return SLOT_COUNT - occupiedSlots.cardinality();
    }

    /** How much longer than their own time toasts stay: the game's option. */
    public double getNotificationDisplayTimeMultiplier() {
        net.minecraft.client.Minecraft mc = getMinecraft();
        net.minecraft.client.Options options = mc == null ? null : mc.options;
        Double value = options == null ? null : options.notificationDisplayTime().get();
        return value == null ? 1.0 : value;
    }

    /** As vanilla's, once a frame: the toasts shown move on (those that slid out go), then waiting ones take slots. */
    public void update() {
        visibleToasts.removeIf(instance -> {
            instance.update();
            if (instance.hasFinishedRendering) {
                occupiedSlots.clear(instance.firstSlotIndex, instance.firstSlotIndex + instance.occupiedSlotCount);
                return true;
            }
            return false;
        });
        if (!queued.isEmpty() && freeSlotCount() > 0) {
            queued.removeIf(toast -> {
                int slots = Math.max(1, toast.occcupiedSlotCount());
                int first = findFreeSlots(slots);
                if (first == -1) {
                    return false;
                }
                visibleToasts.add(new ToastInstance<>(toast, first, slots));
                occupiedSlots.set(first, first + slots);
                return true;
            });
        }
    }

    /** As vanilla's: each toast shown, at its place, unless the HUD is hidden (F1). */
    public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
        net.minecraft.client.Minecraft mc = getMinecraft();
        if (mc != null && mc.gui.hud.isHidden()) {
            return;
        }
        int width = graphics.guiWidth();
        for (ToastInstance<?> instance : visibleToasts) {
            instance.extractRenderState(graphics, width);
        }
    }

    private int findFreeSlots(int slots) {
        if (freeSlotCount() >= slots) {
            int run = 0;
            for (int i = 0; i < SLOT_COUNT; i++) {
                if (occupiedSlots.get(i)) {
                    run = 0;
                } else if (++run == slots) {
                    return i + 1 - slots;
                }
            }
        }
        return -1;
    }

    /** A toast being shown: its slots, and how far it slid in or out (vanilla's timing). */
    public class ToastInstance<T extends Toast> {
        private final T toast;
        final int firstSlotIndex;
        final int occupiedSlotCount;
        private long animationStartTime = -1L;
        private long becameFullyVisibleAt = -1L;
        private Toast.Visibility visibility = Toast.Visibility.SHOW;
        private long fullyVisibleFor;
        private float visiblePortion;
        boolean hasFinishedRendering;

        ToastInstance(T toast) {
            this(toast, 0, 1);
        }

        ToastInstance(T toast, int firstSlotIndex, int occupiedSlotCount) {
            this.toast = toast;
            this.firstSlotIndex = firstSlotIndex;
            this.occupiedSlotCount = occupiedSlotCount;
        }

        public T getToast() {
            return toast;
        }

        public boolean hasFinishedRendering() {
            return hasFinishedRendering;
        }

        private float visiblePortion(long now) {
            float f = Math.clamp((float) (now - animationStartTime) / SLIDE_MS, 0.0F, 1.0F);
            f *= f;
            return visibility == Toast.Visibility.HIDE ? 1.0F - f : f;
        }

        public void update() {
            long now = net.minecraft.util.Util.getMillis();
            if (animationStartTime == -1L) {
                animationStartTime = now;
                visibility = Toast.Visibility.SHOW;
            }
            if (visibility == Toast.Visibility.SHOW && now - animationStartTime <= SLIDE_MS) {
                becameFullyVisibleAt = now;
            }
            fullyVisibleFor = now - becameFullyVisibleAt;
            visiblePortion = visiblePortion(now);
            toast.update(ToastManager.this, fullyVisibleFor);
            Toast.Visibility wanted = toast.getWantedVisibility();
            if (wanted != null && wanted != visibility) {
                animationStartTime = now - (int) ((1.0F - visiblePortion) * SLIDE_MS);
                visibility = wanted;
            }
            hasFinishedRendering = visibility == Toast.Visibility.HIDE && now - animationStartTime > SLIDE_MS;
        }

        public void extractRenderState(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int screenWidth) {
            if (hasFinishedRendering) {
                return;
            }
            graphics.pose().pushMatrix();
            graphics.pose().translate(toast.xPos(screenWidth, visiblePortion), toast.yPos(firstSlotIndex));
            try {
                net.minecraft.client.Minecraft mc = getMinecraft();
                toast.extractRenderState(graphics, mc == null ? null : mc.font, fullyVisibleFor);
            } finally {
                graphics.pose().popMatrix();
            }
        }
    }

    public net.minecraft.client.Minecraft getMinecraft() {
        return minecraft != null ? minecraft
                : net.minecraft.client.Minecraft.kiln$made() ? net.minecraft.client.Minecraft.getInstance() : null;
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
