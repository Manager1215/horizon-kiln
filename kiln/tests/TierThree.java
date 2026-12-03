import io.netty.buffer.Unpooled;
import java.util.List;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * The game's members the census's mods with 11 and more missing symbols name, written by hand (D-345), a line each for
 * kiln/tests/tier_three.rs. It runs as a source file with kiln-runtime.jar and the libraries on the class path.
 */
public class TierThree {
    static Class<?> c(String name) throws Exception {
        return Class.forName(name, false, TierThree.class.getClassLoader());
    }

    public static void main(String[] args) throws Exception {
        // SwingSource has the game's constants; SUCCESS is the predicted swing.
        System.out.println("swing " + List.of(InteractionResult.SwingSource.values()) + " "
                + (((InteractionResult.Success) InteractionResult.SUCCESS).swingSource()
                        == InteractionResult.SwingSource.PREDICTED));

        // A nullable value by a stream codec's halves: a flag, then the value.
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeNullable(7, (FriendlyByteBuf b, Integer v) -> b.writeInt(v));
        buf.writeNullable((Integer) null, (FriendlyByteBuf b, Integer v) -> b.writeInt(v));
        Integer a = buf.readNullable(b -> b.readInt());
        Integer n = FriendlyByteBuf.readNullable(buf, b -> b.readInt());
        System.out.println("nullable " + a + " " + n + " " + buf.readableBytes());

        // The armour sets: a layer a slot, the game's names; map and get.
        ArmorModelSet<ModelLayerLocation> player = ModelLayers.PLAYER_ARMOR;
        System.out.println("armour " + player.get(EquipmentSlot.HEAD).model() + "#" + player.get(EquipmentSlot.HEAD).layer() + " " + player.get(EquipmentSlot.FEET).layer() + " "
                + player.map(ModelLayerLocation::layer).legs() + " " + ModelLayers.ALL_MODELS.contains(player.chest()));

        // Registry ops for data read before the registries are final (Controlify's rule sets).
        System.out.println("placeholder " + (new net.minecraft.util.PlaceholderLookupProvider(
                net.minecraft.core.RegistryAccess.EMPTY).createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE) != null));

        // The constructors and factories mods call, with the game's signatures.
        System.out.println("members "
                + c("net.minecraft.world.inventory.FurnaceMenu").getConstructor(int.class,
                        c("net.minecraft.world.entity.player.Inventory"), c("net.minecraft.world.Container"),
                        c("net.minecraft.world.inventory.ContainerData")).getParameterCount() + " "
                + c("net.minecraft.world.inventory.BrewingStandMenu").getConstructor(int.class,
                        c("net.minecraft.world.entity.player.Inventory"), c("net.minecraft.world.Container"),
                        c("net.minecraft.world.inventory.ContainerData")).getParameterCount() + " "
                + c("net.minecraft.client.multiplayer.PlayerInfo").getConstructor(c("com.mojang.authlib.GameProfile"),
                        boolean.class).getParameterCount() + " "
                + c("net.minecraft.world.level.Level").getMethod("recipeAccess").getReturnType().getSimpleName() + " "
                + c("net.minecraft.core.component.predicates.PotionsPredicate").getMethod("ofPotion",
                        c("net.minecraft.core.Holder")).getReturnType().getSimpleName() + " "
                + c("net.minecraft.client.renderer.entity.ArmorModelSet").getMethod("bake",
                        ArmorModelSet.class, c("net.minecraft.client.model.geom.EntityModelSet"),
                        java.util.function.Function.class).getReturnType().getSimpleName());
    }
}
