import com.mojang.blaze3d.platform.NativeImage;
import net.fabricmc.fabric.api.permission.v1.PermissionContextOwner;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.item.component.Compostable;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * The stand-ins of the top-300 mods that started but missed one of the game's symbols (census 2026-11-27), a line each
 * for kiln/tests/one_symbol.rs: each symbol is there with the game's signature, and what Kiln answers by hand is
 * right (a permission's fallback, a picture's pixels, a compostable's layers). It runs as a source file with
 * kiln-runtime.jar and the libraries on the class path.
 */
public class OneSymbol {
    static Class<?> c(String name) throws Exception {
        return Class.forName(name, false, OneSymbol.class.getClassLoader());
    }

    static boolean method(String owner, String name, Class<?> returns, String... params) throws Exception {
        Class<?>[] types = new Class<?>[params.length];
        for (int i = 0; i < params.length; i++) {
            types[i] = params[i].equals("int") ? int.class : params[i].equals("float") ? float.class
                    : params[i].endsWith("[]") ? c(params[i].substring(0, params[i].length() - 2)).arrayType() : c(params[i]);
        }
        return c(owner).getMethod(name, types).getReturnType() == returns;
    }

    static boolean constructor(String owner, String... params) throws Exception {
        Class<?>[] types = new Class<?>[params.length];
        for (int i = 0; i < params.length; i++) {
            types[i] = params[i].equals("long") ? long.class
                    : params[i].endsWith("[]") ? c(params[i].substring(0, params[i].length() - 2)).arrayType() : c(params[i]);
        }
        return java.lang.reflect.Modifier.isPublic(c(owner).getConstructor(types).getModifiers());
    }

    public static void main(String[] args) throws Exception {
        String mc = "net.minecraft.";
        // Fabric's permission checks: an owner at the moderators' level, no permission mod to ask.
        PermissionContextOwner moderator = new PermissionContextOwner() {
            @Override
            public PermissionSet kiln$permissions() {
                return LevelBasedPermissionSet.MODERATOR;
            }
        };
        Identifier speak = Identifier.parse("voicechat:speak");
        System.out.println("permission " + moderator.checkPermission(speak, PermissionLevel.ALL) + " "
                + moderator.checkPermission(speak, PermissionLevel.ADMINS) + " " + moderator.checkPermission(speak, true)
                + " owners " + PermissionContextOwner.class.isAssignableFrom(c(mc + "world.entity.Entity")) + " "
                + PermissionContextOwner.class.isAssignableFrom(c(mc + "commands.CommandSourceStack")));
        System.out.println("block state " + constructor(mc + "world.level.block.state.BlockState",
                mc + "world.level.block.Block", mc + "world.level.block.state.properties.Property[]",
                "java.lang.Comparable[]") + " "
                + method(mc + "world.level.block.state.BlockState", "getAppearance",
                        c(mc + "world.level.block.state.BlockState"), mc + "world.level.BlockAndLightGetter",
                        mc + "core.BlockPos", mc + "core.Direction", mc + "world.level.block.state.BlockState",
                        mc + "core.BlockPos"));
        System.out.println("chunk " + constructor(mc + "world.level.chunk.ChunkAccess", mc + "world.level.ChunkPos",
                mc + "world.level.chunk.UpgradeData", mc + "world.level.LevelHeightAccessor",
                mc + "world.level.chunk.PalettedContainerFactory", "long", mc + "world.level.chunk.LevelChunkSection[]",
                mc + "world.level.levelgen.blending.BlendingData"));
        NativeImage image = new NativeImage(2, 1, false);
        image.setPixelABGR(0, 0, 0xFF0000FF);
        System.out.println("pixels " + Integer.toHexString(image.getPixels()[0]) + " "
                + Integer.toHexString(image.getPixelsABGR()[0]) + " " + image.getPixels().length);
        Compostable compostable = new Compostable(ResourceKey.create(
                ResourceKey.createRegistryKey(Identifier.withDefaultNamespace("context_int_provider")),
                Identifier.parse("glitchcore:test")));
        System.out.println("compostable " + (compostable.layers() instanceof ResolvableInt.Reference));
        System.out.println("client " + method(mc + "client.multiplayer.ClientLevel", "endFlashState",
                c(mc + "client.renderer.EndFlashState"))
                + " " + method(mc + "client.renderer.BiomeColors", "getAverageWaterColor", int.class,
                        mc + "client.renderer.block.BlockAndTintGetter", mc + "core.BlockPos")
                + " " + (c("com.mojang.blaze3d.platform.Window").getField("monitorManager").getType()
                        == c("com.mojang.blaze3d.platform.MonitorManager")));
        System.out.println("rendering " + method(mc + "client.renderer.entity.player.AvatarRenderer",
                "isPlayerUpsideDown", boolean.class, mc + "world.entity.player.Player")
                + " " + method(mc + "client.renderer.item.ItemStackRenderState", "getModelBoundingBox",
                        c(mc + "world.phys.AABB"))
                + " " + (c(mc + "client.renderer.RenderPipelines").getField("MOJANG_LOGO") != null)
                + " " + method(mc + "client.renderer.entity.layers.CapeLayer", "submit", void.class,
                        "com.mojang.blaze3d.vertex.PoseStack", mc + "client.renderer.SubmitNodeCollector", "int",
                        mc + "client.renderer.entity.state.AvatarRenderState", "float", "float")
                + " " + (c(mc + "client.particle.FireworkParticles$Starter") != null));
    }
}
