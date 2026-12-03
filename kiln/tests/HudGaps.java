// What kiln/tests/hud_gaps.rs checks (D-304): the game's code the HUD, tooltip and camera mods' mixins go into, as
// Kiln's stand-ins run it. One line per check, "ok <what>" or "WRONG <what>: <got>".
import net.minecraft.client.ScrollWheelHandler;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.inventory.tooltip.TooltipComponent;

public class HudGaps {
    static void check(String what, Object got, Object expected) {
        System.out.println((String.valueOf(got).equals(String.valueOf(expected)) ? "ok " : "WRONG ") + what + ": " + got);
    }

    public static void main(String[] args) throws Exception {
        // The wheel's whole notches, the fractions kept (Zoomify's scroll zoom reads them in MouseHandler.onScroll).
        ScrollWheelHandler wheel = new ScrollWheelHandler();
        org.joml.Vector2i half = wheel.onMouseScroll(0.0, 0.5);
        org.joml.Vector2i whole = wheel.onMouseScroll(0.0, 0.5);
        check("a wheel's notches", half.x + " " + half.y + " " + whole.x + " " + whole.y, "0 0 0 1");
        // The smooth camera's easing, as vanilla's (Zoomify's cinematic camera while zoomed).
        net.minecraft.util.SmoothDouble smooth = new net.minecraft.util.SmoothDouble();
        check("the smooth camera's easing", smooth.getNewDeltaValue(1.0, 1.0) + " " + smooth.getNewDeltaValue(0.0, 1.0),
                "0.5 0.5");
        // The window's focus as SDL's events, one at a time (Dynamic FPS's power states).
        org.lwjgl.sdl.SDLEvents.kiln$push(org.lwjgl.sdl.SDLEvents.SDL_EVENT_WINDOW_FOCUS_LOST);
        org.lwjgl.sdl.SDL_Event event = org.lwjgl.sdl.SDL_Event.malloc();
        boolean first = org.lwjgl.sdl.SDLEvents.SDL_PollEvent(event);
        int type = event.type();
        boolean second = org.lwjgl.sdl.SDLEvents.SDL_PollEvent(event);
        check("a window event polled", first + " " + Integer.toHexString(type) + " " + second, "true 20f false");
        // The game's methods the camera and mouse mixins look for (Zoomify's CameraMixin and MouseMixin).
        Class<?> camera = net.minecraft.client.Camera.class;
        check("the camera's and the mouse's methods", camera.getMethod("calculateHudFov", float.class) != null
                && net.minecraft.client.MouseHandler.class.getDeclaredMethod("turnPlayer", double.class) != null, true);
        // A mod's own tooltip picture through the Fabric API's callback (ShulkerBoxTooltip's preview), drawn from (0, 0).
        TooltipComponent data = new TooltipComponent() {};
        ClientTooltipComponent picture = new ClientTooltipComponent() {
            @Override
            public int getHeight(Font font) {
                return 18;
            }

            @Override
            public int getWidth(Font font) {
                return 36;
            }

            @Override
            public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
                graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
            }
        };
        net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback.EVENT
                .register(component -> component == data ? picture : null);
        ClientTooltipComponent made = ClientTooltipComponent.create(data);
        GuiGraphicsExtractor canvas = new GuiGraphicsExtractor(36, 18);
        made.extractImage(null, 0, 0, 36, 18, canvas);
        check("a mod's tooltip picture", (made == picture) + " " + canvas.kiln$ops(), "true [f 1 1 16 16 4287335307]");
        // An effect given again, as the game's update: longer at the same level, then stronger and shorter (Status
        // Effect Bars injects where the duration is written).
        net.minecraft.world.effect.MobEffectInstance effect =
                new net.minecraft.world.effect.MobEffectInstance(null, 100, 0, false, true, true, null);
        boolean longer = effect.update(new net.minecraft.world.effect.MobEffectInstance(null, 200, 0, false, true, true, null));
        int afterLonger = effect.getDuration();
        boolean stronger = effect.update(new net.minecraft.world.effect.MobEffectInstance(null, 50, 1, false, true, true, null));
        boolean weaker = effect.update(new net.minecraft.world.effect.MobEffectInstance(null, 10, 0, false, true, true, null));
        check("an effect given again", longer + " " + afterLonger + " " + stronger + " " + effect.getAmplifier() + " "
                + effect.getDuration() + " " + weaker, "true 200 true 1 50 false");
        // A tooltip's box through the game's TooltipRenderUtil (Iceberg's mixin goes there, D-304): Kiln's dark box
        // around the text area, its first fill the row above the area's top.
        GuiGraphicsExtractor box = new GuiGraphicsExtractor(100, 100);
        net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil.extractTooltipBackground(box, 10, 10, 20, 8,
                null);
        check("Kiln's tooltip box", box.kiln$ops().get(0), "f 7 6 26 1 4027580432");
        // With no mod's mixin in it, a stack's tooltip box is all Kiln's own: no answer, Horizon draws its own.
        check("a tooltip box no mod changed",
                GuiGraphicsExtractor.kiln$tooltipFrame(net.minecraft.world.item.ItemStack.EMPTY, 40, 8), "null");
        // A noise stack of simplex noise seeded as Ambient Environment seeds it: smooth, within -1 to 1, not flat.
        net.minecraft.world.level.levelgen.synth.Noise noise = net.minecraft.world.level.levelgen.synth.NoiseStack.builder()
                .add(new net.minecraft.world.level.levelgen.synth.SimplexNoise(
                        new net.minecraft.world.level.levelgen.WorldgenRandom(
                                new net.minecraft.world.level.levelgen.XoroshiroRandomSource("NOISE_GRASS".hashCode())), true),
                        1.0, 0.5F)
                .build();
        float lowest = 1;
        float highest = -1;
        float steepest = 0;
        for (int i = 0; i < 400; i++) {
            float v = noise.get(i * 0.125, i * 0.05);
            lowest = Math.min(lowest, v);
            highest = Math.max(highest, v);
            steepest = Math.max(steepest, Math.abs(v - noise.get(i * 0.125 + 0.01, i * 0.05)));
        }
        check("a noise stack", lowest > -0.5 && highest < 0.5 && highest - lowest > 0.2 && steepest < 0.05, true);
        // A mod's resolver asked for a column with Horizon's colours (Ambient Environment's darker grass, D-304).
        net.minecraft.world.level.ColorResolver darker = (biome, x, z) -> x == 3 && z == -32 ? 0x102030
                : (biome.getGrassColor(x, z) >> 1) & 0x7F7F7F;
        int[] base = kiln.Tints.colours("-,80a040," + "-,".repeat(254), 0);
        int[] tint = kiln.Tints.answer(darker, 0, 0, -2, base);
        check("a mod's resolver for a column", Integer.toHexString(base[0]) + " " + Integer.toHexString(tint[0]) + " "
                + Integer.toHexString(tint[3]), "80a040 405020 102030");
        // A drip that landed (Drip Sounds' mixin goes into its postMoveUpdate, D-304): the game's drip, run landed with
        // no landing particle of its own; with no mod's mixin in the class, Kiln sends it none (only kiln$ methods).
        net.minecraft.world.level.material.Fluid water = net.minecraft.world.level.material.Fluids.WATER;
        net.minecraft.client.particle.DripParticle.FallAndLandParticle.kiln$landed(null, 0.5, 64.0, 0.5, water);
        net.minecraft.client.particle.DripParticle.FallAndLandParticle drip =
                new net.minecraft.client.particle.DripParticle.FallAndLandParticle(null, 0.5, 64.0, 0.5, water, null, null);
        boolean mixed = java.util.Arrays.stream(drip.getClass().getDeclaredMethods())
                .anyMatch(m -> m.getName().contains("$") && !m.getName().startsWith("kiln$"));
        check("a drip's landing", (drip.getType() == water) + " " + drip.gravity + " " + (drip.lifetime >= 64) + " "
                + mixed, "true 0.06 true false");
    }
}
