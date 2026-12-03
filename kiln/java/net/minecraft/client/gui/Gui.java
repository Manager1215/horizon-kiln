package net.minecraft.client.gui;

import net.minecraft.client.gui.screens.Screen;

/** Kiln's stand-in for {@code Gui}: Horizon's screens. Kiln can't show a mod's screen yet: opening one is logged. */
public class Gui {
    public final Hud hud;
    /** The way the game's messages reach the chat, for the mods' mixins on it (D-307). */
    private final net.minecraft.client.multiplayer.chat.ChatListener chatListener;

    private final net.minecraft.client.Minecraft minecraft;

    public Gui(net.minecraft.client.Minecraft minecraft) {
        this.minecraft = minecraft;
        hud = new Hud(minecraft);
        chatListener = new net.minecraft.client.multiplayer.chat.ChatListener(minecraft);
    }

    /**
     * Kiln's own: the Gui when a mod's code in the usual constructor threw (D-361), its HUD made by Kiln's own
     * constructor, which the mods' constructor mixins don't name.
     */
    public Gui(net.minecraft.client.Minecraft minecraft, boolean bare) {
        this.minecraft = minecraft;
        hud = new Hud(minecraft, bare);
        chatListener = new net.minecraft.client.multiplayer.chat.ChatListener(minecraft);
    }

    /**
     * The game's toasts, as vanilla's field: a mod may put its own manager here (Advancement Plaques' wrapper, which
     * an access widener makes writable, D-337), and the frame updates and draws the one here.
     */
    public net.minecraft.client.gui.components.toasts.ToastManager toastManager =
            new net.minecraft.client.gui.components.toasts.ToastManager();

    /** The frame's canvas, while {@link #kiln$frame} draws: vanilla's {@code extractRenderState} makes it. */
    private GuiGraphicsExtractor kiln$graphics;

    /** The screen on top in the window's game, as it said with the tick; none while playing. */
    public Screen screen() {
        return kiln.Screens.open();
    }

    /** The game's toasts. */
    public net.minecraft.client.gui.components.toasts.ToastManager toastManager() {
        return toastManager;
    }

    /**
     * The screen shown: the window's game's, set as the game opens or closes one ({@link kiln.Screens}), the one
     * before removed and the new one made ready, with Fabric's screen events. A mod's screen is shown over the game's.
     */
    public void setScreen(Screen screen) {
        boolean shown = !kiln.Screens.ignored(screen);
        Screen old = shown ? kiln.Screens.leaving(screen) : null;
        if (old != null) {
            // As vanilla, here and with the field still the old screen: mixins hook just after this call (Resourceful
            // Config saves the config its screen changed there).
            this.screen = old;
            old.removed();
        }
        // As vanilla sets its field: where Architectury's SET_SCREEN changes or cancels the screen (D-215).
        this.screen = screen;
        if (shown) {
            kiln.Screens.set(screen, old);
        }
    }

    /** The screen's field, as vanilla's (only {@link #setScreen} writes it: {@link #screen()} is the open one). */
    private Screen screen;

    /** The loading overlay over the game: Kiln's game shows none to the mods. */
    public net.minecraft.client.gui.screens.Overlay overlay() {
        return null;
    }

    /** The screen {@link #kiln$extractScreen} draws, with its pointer and partial tick; null for the HUD's frame. */
    private Screen kiln$screen;
    private int kiln$mouseX;
    private int kiln$mouseY;
    private float kiln$partialTick;

    /**
     * Kiln's own: the open screen drawn on {@code graphics} (D-215), through vanilla's {@link #extractRenderState(
     * net.minecraft.client.DeltaTracker, boolean, boolean)}, where the mods wrap its call (Fabric's and Architectury's
     * screen drawing events). {@link kiln.ContainerScreens} and {@link kiln.Screens} call it each tick.
     */
    public void kiln$extractScreen(GuiGraphicsExtractor graphics, Screen screen, int mouseX, int mouseY,
            float partialTick) {
        kiln$screen = screen;
        kiln$mouseX = mouseX;
        kiln$mouseY = mouseY;
        kiln$partialTick = partialTick;
        try {
            kiln$frame(graphics);
        } finally {
            kiln$screen = null;
        }
    }

    /**
     * Kiln's own: the frame's HUD on {@code graphics}, through vanilla's {@link #extractRenderState(
     * net.minecraft.client.DeltaTracker, boolean, boolean)}, where the mods' mixins hook it (Ping Wheel's, Sodium
     * Extra's, D-337).
     */
    public void kiln$frame(GuiGraphicsExtractor graphics) {
        kiln$graphics = graphics;
        try {
            // Through the game's frame (GameRenderer.extract, D-357), which ends with this HUD's extractRenderState.
            net.minecraft.client.renderer.GameRenderer renderer = minecraft != null ? minecraft.gameRenderer : null;
            if (renderer != null) {
                renderer.extract(net.minecraft.client.DeltaTracker.KILN_FRAME, true);
            } else {
                extractRenderState(net.minecraft.client.DeltaTracker.KILN_FRAME, true, true);
            }
        } finally {
            kiln$graphics = null;
        }
    }

    /**
     * As vanilla's, its only method of this name (a mod's mixin that names it without a descriptor gets the first, so
     * there is one, D-337): the HUD's layers ({@link Hud#extractRenderState}) then the toasts, updated and drawn; or,
     * in Kiln's screen pass ({@link #kiln$extractScreen}), the open screen. Kiln draws the HUD each frame and the
     * screen each tick on canvases of their own, so one call draws one of them. Outside those it draws nothing.
     */
    public void extractRenderState(net.minecraft.client.DeltaTracker deltaTracker, boolean renderLevel,
            boolean resourcesLoaded) {
        GuiGraphicsExtractor graphics = kiln$graphics;
        if (graphics == null) {
            return;
        }
        Screen screen = kiln$screen;
        if (screen != null) {
            screen.extractRenderStateWithTooltipAndSubtitles(graphics, kiln$mouseX, kiln$mouseY, kiln$partialTick);
            return;
        }
        hud.extractRenderState(graphics, deltaTracker);
        net.minecraft.client.gui.components.toasts.ToastManager toasts = toastManager;
        if (toasts != null) {
            // A mod's toast that throws loses its drawing, not the frame's HUD and the tick (said once by its kind).
            try {
                toasts.update();
                toasts.extractRenderState(graphics);
            } catch (RuntimeException | LinkageError e) {
                if (kiln$toastFailures.add(toasts.getClass().getName() + " " + e.getClass().getName())) {
                    kiln.Native.log("Kiln: the toasts of " + toasts.getClass().getName() + " failed to draw: " + e);
                }
            }
        }
    }

    /** The toasts' failures said so far (D-337). */
    private final java.util.Set<String> kiln$toastFailures = new java.util.HashSet<>();
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public java.lang.Object overlay;
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public void setOverlay(net.minecraft.client.gui.screens.Overlay p0) { kiln.Missing.called("net.minecraft.client.gui.Gui.setOverlay"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    public net.minecraft.client.resources.SplashManager splashManager() { kiln.Missing.called("net.minecraft.client.gui.Gui.splashManager"); return null; }
    public void handleKeybinds() { kiln.Missing.called("net.minecraft.client.gui.Gui.handleKeybinds"); }
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.

    public net.minecraft.client.multiplayer.chat.ChatListener chatListener() {
        return chatListener;
    }
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
    // Generated by tools/kiln-stubs.py: what the mods use that isn't written by hand yet; names and signatures only.
    // End of what tools/kiln-stubs.py generated.
}
