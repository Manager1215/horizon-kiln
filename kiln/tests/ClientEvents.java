// What kiln/tests/client_events.rs checks (D-339): the client's handlers hold the game's calls where the mods'
// client mixins inject (Iceberg's take-item hook at ItemStack.shrink, Puzzles Lib's join after LocalPlayer.resetPos, YACL's close,
// Architectury's quit),
// the take-item packet keeps its fields, and the client's copy of a taken item is its own.
// One line per check, "ok <what>" or "WRONG <what>: <got>".
import java.io.InputStream;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

public class ClientEvents {
    static void check(String what, Object got, Object expected) {
        System.out.println((String.valueOf(got).equals(String.valueOf(expected)) ? "ok " : "WRONG ") + what + ": " + got);
    }

    /** Whether {@code method} of {@code owner} calls {@code calledOwner.called}. */
    static boolean calls(String owner, String method, String calledOwner, String called) throws Exception {
        try (InputStream in = ClassLoader.getSystemResourceAsStream(owner + ".class")) {
            ClassNode node = new ClassNode();
            new ClassReader(in.readAllBytes()).accept(node, 0);
            for (MethodNode m : node.methods) {
                if (!m.name.equals(method)) {
                    continue;
                }
                for (AbstractInsnNode insn : m.instructions) {
                    if (insn instanceof MethodInsnNode call && call.owner.equals(calledOwner) && call.name.equals(called)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static void main(String[] args) throws Exception {
        String listener = "net/minecraft/client/multiplayer/ClientPacketListener";
        check("handleTakeItemEntity shrinks the taken stack (Iceberg's hook)",
                calls(listener, "handleTakeItemEntity", "net/minecraft/world/item/ItemStack", "shrink"), true);
        check("handleLogin resets the player's position (Puzzles Lib's join)",
                calls(listener, "handleLogin", "net/minecraft/client/player/LocalPlayer", "resetPos"), true);
        check("LivingEntity.take hands the take to the client",
                calls("net/minecraft/world/entity/LivingEntity", "take", listener, "kiln$take"), true);

        String minecraft = "net/minecraft/client/Minecraft";
        check("exitWorldAndClose closes the client (YACL's hook)", calls(minecraft, "exitWorldAndClose", minecraft, "close"),
                true);
        check("disconnect clears the narrator (Architectury's quit)",
                calls(minecraft, "disconnect", "net/minecraft/client/GameNarrator", "clear"), true);

        check("renderFrame turns to the extract (Iceberg's render tick)",
                calls(minecraft, "renderFrame", "net/minecraft/util/profiling/ProfilerFiller", "popPush"), true);

        ClientboundTakeItemEntityPacket packet = new ClientboundTakeItemEntityPacket(7, 3, 2);
        check("the packet's fields", packet.getItemId() + " " + packet.getPlayerId() + " " + packet.getAmount(), "7 3 2");

        ItemEntity item = new ItemEntity(null, 1, 2, 3, new ItemStack(Item.kiln$byId("minecraft:diamond"), 3));
        ItemEntity copy = item.kiln$copyForClient();
        check("the client's copy has the item's id", copy.getId() == item.getId(), true);
        copy.getItem().shrink(3);
        net.minecraft.world.entity.player.Inventory inventory = new net.minecraft.client.player.LocalPlayer().getInventory();
        net.minecraft.core.NonNullList<ItemStack> items = net.minecraft.core.NonNullList.withSize(
                net.minecraft.world.entity.player.Inventory.INVENTORY_SIZE, ItemStack.EMPTY);
        items.set(0, new ItemStack(Item.kiln$byId("minecraft:stick"), 1));
        items.set(1, new ItemStack(Item.kiln$byId("minecraft:diamond"), 3));
        inventory.kiln$set(items, 0);
        ItemStack diamonds = new ItemStack(Item.kiln$byId("minecraft:diamond"), 2);
        check("a pickup's slot: onto the diamonds, else the first free one",
                inventory.getSlotWithRemainingSpace(diamonds) + " " + inventory.getFreeSlot() + " "
                        + inventory.getSlotWithRemainingSpace(new ItemStack(Item.kiln$byId("minecraft:apple"), 1)),
                "1 2 -1");
        check("shrinking the copy leaves the server's item", item.getItem().getCount() + " " + copy.getItem().isEmpty(),
                "3 true");
    }
}
