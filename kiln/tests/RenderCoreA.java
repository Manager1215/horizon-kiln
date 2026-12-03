/**
 * The stand-ins of the census's "rendering core" mods, first 20 (D-325), a line each for kiln/tests/render_core_a.rs:
 * the game's GuiGraphicsExtractor constructor with a pose (MaLiLib's and Litematica's screens), and members the
 * generator makes for them, for loading only (Sodium, Iris, EnhancedVisuals, Better F3, Distant Horizons), and Player.actuallyHurt, which the hurt bridge row runs. It runs as
 * a source file with kiln-runtime.jar and the libraries on the class path.
 */
public class RenderCoreA {
    static Class<?> c(String name) throws Exception {
        return Class.forName(name, false, RenderCoreA.class.getClassLoader());
    }

    static boolean has(String owner, String name) throws Exception {
        for (java.lang.reflect.Method m : c(owner).getMethods()) {
            if (m.getName().equals(name)) {
                return true;
            }
        }
        for (java.lang.reflect.Field f : c(owner).getFields()) {
            if (f.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }

    public static void main(String[] args) throws Exception {
        String mc = "net.minecraft.";
        System.out.println("extractor " + java.lang.reflect.Modifier.isPublic(c(mc + "client.gui.GuiGraphicsExtractor")
                .getConstructor(c(mc + "client.Minecraft"), c("org.joml.Matrix3x2fStack"),
                        c(mc + "client.renderer.state.gui.GuiRenderState"), int.class, int.class).getModifiers()));
        System.out.println("loading " + has("com.mojang.blaze3d.buffers.Std140Builder", "onStack")
                + " " + has(mc + "client.Minecraft", "getShaderManager")
                + " " + has(mc + "client.renderer.LevelTargetBundle", "MAIN_TARGETS")
                + " " + has(mc + "client.renderer.GameRenderer", "getAppliedPostEffects")
                + " " + (c(mc + "client.renderer.chunk.ChunkSectionLayerGroup") != null));
        // EnhancedVisuals' PlayerMixin goes into Player's own actuallyHurt, which the hurt bridge row runs.
        System.out.println("hurt " + (c(mc + "world.entity.player.Player").getDeclaredMethod("actuallyHurt",
                c(mc + "server.level.ServerLevel"), c(mc + "world.damagesource.DamageSource"), float.class) != null)
                + " " + (c(mc + "client.renderer.RenderPipelines").getField("MOJANG_LOGO") != null));
        // D-348: a static id the game makes from strings is the same id in the stand-in, not null (Sodium Extra's
        // PaniniProjection puts PostChain.MAIN_TARGET_ID in a Set.of at its class's start).
        System.out.println("ids " + c(mc + "client.renderer.PostChain").getField("MAIN_TARGET_ID").get(null)
                + " " + c(mc + "world.item.SmithingTemplateItem").getField("EMPTY_SLOT_HELMET").get(null)
                + " " + c("net.fabricmc.fabric.api.message.v1.ServerMessageDecoratorEvent").getField("CONTENT_PHASE").get(null));
    }
}
