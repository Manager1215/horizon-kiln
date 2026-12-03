package kiln;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import net.minecraft.client.Minecraft;

/**
 * The minimap a Java minimap mod shows, by its own settings (D-338): Xaero's Minimap and JourneyMap draw theirs with
 * the game's GPU classes (render pipelines, GPU textures, picture-in-picture renderers), which Horizon replaces, so
 * Kiln reads where, how big, how near, turning or not and round or not their minimap is from their configuration, each
 * tick, and Horizon draws its own minimap of the loaded chunks so ({@code native_minimap}). {@link Back} says it as
 * {@code minimap}: {@code <corner> <size> <blocks per pixel> <rotate> <round>} (corner 0 top left, 1 top right, 2 bottom
 * left, 3 bottom right; the size a side in GUI pixels; rotate and round 0 or 1), or "-" when no mod shows one. The
 * mods' own minimap drawing, waypoints and entity icons are not drawn.
 */
public final class Minimaps {
    private Minimaps() {}

    /** Whether reading a mod's settings failed and was said in Kiln's log, once per mod. */
    private static boolean xaeroSaid, journeySaid;

    /** What the minimap mods ask for now, or "-". */
    static String asked(Minecraft mc) {
        int scale = 1;
        try {
            scale = Math.max(1, mc.getWindow().getGuiScale());
        } catch (RuntimeException | LinkageError e) {
            // a window not made yet: GUI pixels as screen pixels
        }
        String xaero = xaero(scale);
        String journey = xaero == null ? journeyMap(scale) : null;
        String now = xaero != null ? xaero : journey != null ? journey : "-";
        if (!now.equals(said)) {
            said = now;
            Native.log("kiln: Horizon's minimap " + ("-".equals(now) ? "shows no mod's minimap"
                    : "shows " + (xaero != null ? "Xaero's Minimap" : "JourneyMap") + "'s minimap: " + now) + " (D-338)");
        }
        return now;
    }

    /** The minimap last said in Kiln's log. */
    private static String said = "-";

    /** The value for a minimap, its numbers bounded as Horizon takes them. */
    static String value(int corner, double size, double blocksPerPixel, boolean rotate, boolean round) {
        double side = Double.isFinite(size) ? Math.max(32, Math.min(256, size)) : 64;
        double bpp = Double.isFinite(blocksPerPixel) && blocksPerPixel > 0
                ? Math.max(0.125, Math.min(16, blocksPerPixel)) : 1;
        return corner + " " + (float) side + " " + (float) bpp + " " + (rotate ? 1 : 0) + " " + (round ? 1 : 0);
    }

    private static Class<?> loaded(String name) {
        try {
            return Class.forName(name, false, Minimaps.class.getClassLoader());
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    private static Object call(Object on, String name) throws ReflectiveOperationException {
        Method m = on.getClass().getMethod(name);
        m.setAccessible(true);
        return m.invoke(on);
    }

    private static Object field(Object on, String name) throws ReflectiveOperationException {
        Field f = on.getClass().getField(name);
        f.setAccessible(true);
        return f.get(on);
    }

    /**
     * Xaero's Minimap (its HUD module {@code BuiltInHudModules.MINIMAP}): on while the module is active; its corner is
     * the module's transform's ({@code fromRight}, {@code fromBottom}); its size {@code
     * MinimapConfigClientUtils.getEffectiveMinimapSize()} in Xaero's minimap pixels, times its minimap scale, in GUI
     * pixels; its zoom {@code getActualZoom(ZOOM)} map pixels per block; {@code getEffectiveNorthLocked}, the shape
     * option (1 is round).
     */
    static String xaero(int guiScale) {
        Class<?> hudMod = loaded("xaero.common.HudMod");
        if (hudMod == null) {
            return null;
        }
        try {
            Object mod = hudMod.getField("INSTANCE").get(null);
            if (mod == null) {
                return null;
            }
            Object manager = call(call(mod, "getHudConfigs"), "getClientConfigManager");
            Class<?> configOption = loaded("xaero.lib.common.config.option.ConfigOption");
            Method effective = manager.getClass().getMethod("getEffective", configOption);
            Class<?> options = loaded("xaero.hud.minimap.common.config.option.MinimapProfiledConfigOptions");
            Class<?> modules = loaded("xaero.hud.minimap.BuiltInHudModules");
            Object module = modules.getField("MINIMAP").get(null);
            Class<?> managerType = loaded("xaero.lib.client.config.ClientConfigManager");
            if (!(boolean) module.getClass().getMethod("isActive", managerType).invoke(module, manager)) {
                return null;
            }
            Object transform = call(module, "getUsedTransform");
            boolean right = transform != null && (boolean) field(transform, "fromRight");
            boolean bottom = transform != null && (boolean) field(transform, "fromBottom");
            Class<?> utils = loaded("xaero.hud.minimap.config.util.MinimapConfigClientUtils");
            int size = (int) utils.getMethod("getEffectiveMinimapSize").invoke(null);
            float minimapScale = 1;
            Class<?> gui = loaded("xaero.hud.gui.util.GuiUtils");
            if (gui != null) {
                minimapScale = (float) gui.getMethod("getMinimapScale", managerType).invoke(null, manager);
            }
            double zoom = (double) utils.getMethod("getActualZoom", configOption)
                    .invoke(null, options.getField("ZOOM").get(null));
            boolean north = (boolean) utils.getMethod("getEffectiveNorthLocked", int.class, int.class)
                    .invoke(null, size, 0);
            Object shape = effective.invoke(manager, options.getField("SHAPE").get(null));
            boolean round = shape instanceof Number n && n.intValue() == 1;
            int corner = (bottom ? 2 : 0) + (right ? 1 : 0);
            double side = size * (minimapScale > 0 ? minimapScale : 1) / guiScale;
            return value(corner, side, zoom > 0 ? 1 / zoom : 1, !north, round);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            if (!xaeroSaid) {
                xaeroSaid = true;
                Native.log("kiln: Xaero's Minimap's settings could not be read for Horizon's minimap (D-338): " + e);
            }
            return null;
        }
    }

    /**
     * JourneyMap (its active minimap preset, {@code JourneymapClient.getActiveMiniMapProperties()}): on while {@code
     * enabled}; its corner {@code position} (TopRight is its default; the centred and custom ones go to the nearest
     * corner by {@code positionX}/{@code positionY}); its size {@code getSize()} screen pixels; its zoom level halves
     * the blocks per pixel each step in ({@code zoomLevel}, 0 is a block a pixel); turning with the player when its
     * {@code orientation} is {@code PlayerHeading}; round when its {@code shape} is {@code Circle}.
     */
    static String journeyMap(int guiScale) {
        Class<?> client = loaded("journeymap.client.JourneymapClient");
        if (client == null) {
            return null;
        }
        try {
            Object instance = client.getMethod("getInstance").invoke(null);
            if (instance == null) {
                return null;
            }
            Object props = call(instance, "getActiveMiniMapProperties");
            if (props == null || !Boolean.TRUE.equals(call(field(props, "enabled"), "get"))) {
                return null;
            }
            String position = String.valueOf(call(field(props, "position"), "get"));
            int corner = switch (position) {
                case "TopLeft" -> 0;
                case "BottomLeft" -> 2;
                case "BottomRight" -> 3;
                case "TopRight" -> 1;
                default -> {
                    Object x = call(field(props, "positionX"), "get");
                    Object y = call(field(props, "positionY"), "get");
                    boolean right = !(x instanceof Number n) || n.floatValue() >= 0.5f;
                    boolean bottom = y instanceof Number n && n.floatValue() >= 0.5f;
                    yield (bottom ? 2 : 0) + (right ? 1 : 0);
                }
            };
            double side;
            try {
                side = ((Number) call(props, "getSize")).doubleValue() / guiScale;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                Object percent = call(field(props, "sizePercent"), "get");
                side = 128 * (percent instanceof Number n ? n.doubleValue() : 30) / 100;
            }
            Object level = call(field(props, "zoomLevel"), "get");
            int zoom = level instanceof Number n ? n.intValue() : 0;
            String orientation = String.valueOf(call(field(props, "orientation"), "get"));
            String shape = String.valueOf(call(field(props, "shape"), "get"));
            return value(corner, side, Math.pow(2, -zoom), "PlayerHeading".equals(orientation),
                    "Circle".equals(shape));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            if (!journeySaid) {
                journeySaid = true;
                Native.log("kiln: JourneyMap's settings could not be read for Horizon's minimap (D-338): " + e);
            }
            return null;
        }
    }
}
