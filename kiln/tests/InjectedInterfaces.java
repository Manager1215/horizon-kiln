import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.item.v1.FabricItem;

/**
 * The Fabric API's injected interfaces on Kiln's stand-ins (D-346), a line each for kiln/tests/injected_interfaces.rs.
 * It runs as a source file with kiln-runtime.jar and the libraries on the class path.
 */
public class InjectedInterfaces {
    static Class<?> c(String name) throws Exception {
        return Class.forName(name, false, InjectedInterfaces.class.getClassLoader());
    }

    static void has(String game, String fabric) throws Exception {
        Class<?> g = c("net.minecraft." + game);
        Class<?> f = c("net.fabricmc.fabric.api." + fabric);
        System.out.println(g.getName().substring(g.getName().lastIndexOf('.') + 1) + " "
                + f.getName().substring(f.getName().lastIndexOf('.') + 1) + " " + f.isAssignableFrom(g));
    }

    static boolean ctor(String game, int params) throws Exception {
        for (var k : c("net.minecraft." + game).getConstructors()) {
            if (k.getParameterCount() == params) {
                return true;
            }
        }
        return false;
    }

    public static void main(String[] args) throws Exception {
        has("world.item.Item", "item.v1.FabricItem");
        has("client.renderer.block.dispatch.BlockStateModel", "client.renderer.v1.model.FabricBlockStateModel");
        has("client.renderer.block.dispatch.BlockStateModelPart", "client.renderer.v1.model.FabricBlockStateModelPart");
        has("client.resources.model.ModelManager", "client.model.loading.v1.FabricModelManager");
        has("world.level.BlockGetter", "blockgetter.v2.FabricBlockGetter");
        has("client.renderer.block.BlockAndTintGetter", "blockgetter.v2.FabricBlockGetter");
        has("world.level.block.entity.BlockEntity", "blockgetter.v2.RenderDataBlockEntity");
        has("client.renderer.texture.TextureAtlas", "client.renderer.v1.sprite.FabricTextureAtlas");
        has("world.item.crafting.RecipeManager", "recipe.v1.FabricRecipeManager");
        has("world.level.storage.ValueInput", "serialization.v1.value.FabricValueInput");
        has("world.level.block.Block", "block.v1.FabricBlock");
        has("world.level.block.state.BlockBehaviour$Properties", "block.v1.FabricBlock$FabricProperties");
        has("client.renderer.state.gui.GuiRenderState", "client.rendering.v1.FabricRenderState");
        has("client.renderer.state.level.LevelRenderState", "client.rendering.v1.FabricRenderState");
        has("client.renderer.state.level.SkyRenderState", "client.rendering.v1.FabricRenderState");
        has("client.renderer.state.level.PlayerRenderState", "client.rendering.v1.FabricRenderState");
        has("client.renderer.state.level.CameraRenderState", "client.rendering.v1.FabricRenderState");

        // The game's members the same mods name, by hand: constructors by their parameter count, a field, a type.
        System.out.println("members " + ctor("client.player.LocalPlayer", 9) + " " + ctor("world.level.dimension.DimensionType", 16)
                + " " + ctor("server.network.ServerGamePacketListenerImpl", 4) + " "
                + c("net.minecraft.client.Minecraft").getMethod("getShaderManager").getReturnType().getSimpleName() + " "
                + c("net.minecraft.client.renderer.state.gui.GuiRenderState").getField("isHudHidden").getType());
        System.out.println("dimension " + new net.minecraft.world.level.dimension.DimensionType(false, true, false, false,
                1.0, -64, 384, 384, null, 0.5F, null, null, null, null, null, java.util.Optional.empty()).minY());

        // A render state's data, by its key: set, read, a missing key's fallback, cleared by a null.
        FabricRenderState state = new FabricRenderState() {};
        RenderStateDataKey<String> key = RenderStateDataKey.create(() -> "kiln:test");
        RenderStateDataKey<String> other = RenderStateDataKey.create(() -> "kiln:other");
        state.setData(key, "v");
        String read = state.getData(key);
        String fallback = state.getDataOrDefault(other, "d");
        state.setData(key, null);
        System.out.println("data " + read + " " + fallback + " " + state.getData(key));

        // FabricItem's defaults: the update animation plays, breaking doesn't go on.
        FabricItem item = new FabricItem() {};
        System.out.println("item " + item.allowComponentsUpdateAnimation(null, null, null, null) + " "
                + item.allowContinuingBlockBreaking(null, null, null));
    }
}
