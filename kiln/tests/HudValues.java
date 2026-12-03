// What kiln/tests/hud_values.rs checks (D-267): values of the game's that mods' HUD code reads, as the game has them.
// One line per check, "ok <what>" or "WRONG <what>: <got>".
import java.util.Arrays;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.InventoryMenu;

public class HudValues {
    static void check(String what, Object got, Object expected) {
        System.out.println((String.valueOf(got).equals(String.valueOf(expected)) ? "ok " : "WRONG ") + what + ": " + got);
    }

    public static void main(String[] args) {
        // Uku's Armor HUD reads it through an accessor at start (getArmorItems streams it each frame).
        check("InventoryMenu.SLOT_IDS", Arrays.toString(InventoryMenu.SLOT_IDS), Arrays.toString(
                new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}));
        // Collective marks the entities it has seen with a tag (entityTags().contains, then addTag).
        Entity entity = new Entity() {};
        check("a new entity's tags", entity.entityTags(), "[]");
        check("a tag added", entity.addTag("collective.checked") + " " + entity.entityTags(), "true [collective.checked]");
        check("the same tag again", entity.addTag("collective.checked"), false);
        check("a tag removed", entity.removeTag("collective.checked") + " " + entity.entityTags(), "true []");
        // Tree Harvester wants the player crouching.
        entity.setShiftKeyDown(true);
        check("crouching while sneaking", entity.isCrouching() + " " + entity.isSteppingCarefully(), "true true");
        // What a mod draws inside the player's bars goes over Horizon's bars (AppleSkin), the rest where it was.
        net.minecraft.client.gui.GuiGraphicsExtractor g = new net.minecraft.client.gui.GuiGraphicsExtractor(320, 240);
        g.fill(0, 0, 1, 1, 0xFF000000);
        String previous = g.kiln$layer("minecraft:player_health");
        g.fill(1, 1, 2, 2, 0xFF000000);
        g.kiln$layer(previous);
        g.fill(2, 2, 3, 3, 0xFF000000);
        check("draws over a layer of Horizon's", g.kiln$ops() + " " + g.kiln$layered(),
                "[f 0 0 1 1 4278190080, f 2 2 1 1 4278190080] {minecraft:player_health=[f 1 1 1 1 4278190080]}");
    }
}
