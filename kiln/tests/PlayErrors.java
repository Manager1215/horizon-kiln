// What kiln/tests/play_errors.rs checks (D-354, D-356, D-357): the stand-ins' members that stopped tried top-300 mods while
// they played, with what they answer now. One line per check, "ok <what>" or "WRONG <what>: <got>".
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class PlayErrors {
    static void check(String what, Object got, Object expected) {
        System.out.println((String.valueOf(got).equals(String.valueOf(expected)) ? "ok " : "WRONG ") + what + ": " + got);
    }

    public static void main(String[] args) throws Exception {
        // ViaFabricPlus reads every type's dimensions field and their attachments (EntityDimensionDiff).
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE,
                net.minecraft.resources.Identifier.parse("kiln_test:box"));
        var type = net.minecraft.world.entity.EntityType.Builder
                .<net.minecraft.world.entity.Entity>createNothing(net.minecraft.world.entity.MobCategory.MISC)
                .sized(2.0F, 3.0F).eyeHeight(2.5F).build(key);
        check("a built type's dimensions field", type.dimensions != null, true);
        check("its width and height", type.dimensions.width() + " " + type.dimensions.height(), "2.0 3.0");
        check("its eye height, as the builder said", type.dimensions.eyeHeight(), 2.5F);
        check("getDimensions gives the field", type.getDimensions() == type.dimensions, true);
        check("attachments are there", type.dimensions.attachments() != null, true);
        var old = new net.minecraft.world.entity.EntityDimensions(1.0F, 1.0F, 0.5F,
                type.dimensions.attachments(), false);
        type.dimensions = old;
        check("a mod's dimensions put in the field are the type's", type.getWidth() + " " + type.getDimensions().eyeHeight(),
                "1.0 0.5");

        // Wakes casts the client's level to the renderer's BlockAndTintGetter.
        check("ClientLevel is a BlockAndTintGetter",
                net.minecraft.client.renderer.block.BlockAndTintGetter.class.isAssignableFrom(
                        net.minecraft.client.multiplayer.ClientLevel.class), true);

        // Chat Patches' condition on the command history; the history reads the game folder's file.
        Path folder = Files.createTempDirectory("kiln-play-errors");
        Files.write(folder.resolve("command_history.txt"), List.of("/time set day", "/gamemode creative"));
        var history = new net.minecraft.client.CommandHistory(folder);
        history.addCommand("/gamemode creative");
        history.addCommand("/tp @s 0 100 0");
        check("the command history: the file's, then the new ones, no repeat", history.history(),
                "[/time set day, /gamemode creative, /tp @s 0 100 0]");

        // Better Combat lists its weapon attributes in the server's data.
        check("the server's data is a resource manager", kiln.Resources.DATA != kiln.Resources.INSTANCE
                && kiln.Resources.DATA instanceof net.minecraft.server.packs.resources.ResourceManager, true);

        // Better Combat's weapon fallback reads every item's attribute modifiers: none, not null, for a mod's item.
        var item = new net.minecraft.world.item.Item(new net.minecraft.world.item.Item.Properties().setId(
                net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM,
                        net.minecraft.resources.Identifier.parse("kiln_test:stick"))));
        check("a mod's item has empty attribute modifiers",
                item.components().get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS),
                net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);

        // Better Combat's attack box: the look's direction (south at yaw 0, east at -90, down at pitch 90).
        check("directionFromRotation", round(net.minecraft.world.phys.Vec3.directionFromRotation(0, 0)) + " "
                + round(net.minecraft.world.phys.Vec3.directionFromRotation(0, -90)) + " "
                + round(net.minecraft.world.phys.Vec3.directionFromRotation(90, 0)), "0 0 1 1 0 0 0 -1 0");

        // Ping Wheel's projection: a PoseStack's last pose, pushed, turned and popped (D-357).
        var poses = new com.mojang.blaze3d.vertex.PoseStack();
        poses.pushPose();
        poses.translate(1, 2, 3);
        poses.rotate(com.mojang.math.Axis.YP.rotationDegrees(90));
        var v = poses.last().pose().transformPosition(new org.joml.Vector3f(1, 0, 0));
        check("a pose turned and moved", Math.round(v.x) + " " + Math.round(v.y) + " " + Math.round(v.z), "1 2 2");
        poses.popPose();
        check("popped back to the identity", poses.last().pose().equals(new org.joml.Matrix4f()), true);

        // Better Combat writes its weapon registry into a Fabric buffer at the server's start.
        var buf = net.fabricmc.fabric.api.networking.v1.FriendlyByteBufs.create();
        buf.writeBoolean(true);
        check("a Fabric buffer is written and read", buf.readBoolean(), true);
    }

    static String round(net.minecraft.world.phys.Vec3 v) {
        return Math.round(v.x) + " " + Math.round(v.y) + " " + Math.round(v.z);
    }
}
