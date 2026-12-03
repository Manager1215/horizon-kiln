package kiln;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.CraftingMenu;

/**
 * The game's own menus a mod's command opens without their block (D-216): invsee's {@code /ec} (the player's ender
 * chest in a {@code ChestMenu}) and {@code /craft} (a {@code CraftingMenu} anywhere). The game shows each as it shows
 * its block's (the window, its slots and its clicks are the game's); Kiln names which one (the {@code open_menu}
 * effect) and the game opens it once the command's turn is over. A menu the code of a bridge row's method opens is
 * shown the same way (D-243: easeon-ss-handychest's ender chest from an item use). A menu type is added here and in
 * the game's side ({@code command_menus} in Kiln's Rust) together.
 */
public final class CommandMenus {
    private CommandMenus() {}

    /**
     * The game's menu {@code menu} is, as the game opens it: {@code ender_chest}, {@code crafting}; null for one Kiln
     * doesn't open (another player's ender chest, a chest over a mod's own container, a mod's own menu type).
     */
    static String kind(AbstractContainerMenu menu, ServerPlayer player) {
        // The ender chest's own menu: three rows over this very player's ender chest (another player's is empty here).
        if (menu instanceof ChestMenu chest && chest.getRowCount() == 3
                && chest.getContainer() == player.getEnderChestInventory()) {
            return "ender_chest";
        }
        // A crafting table's, a mod's subclass included (invsee's stays valid away from a table, as Kiln's does).
        if (menu instanceof CraftingMenu) {
            return "crafting";
        }
        return null;
    }

    /**
     * After a server call that ran a mod's code as {@code player} (a command, a bridge row's method such as {@code
     * ServerPlayerGameMode.useItem}): the game's own menu the code opened, as the {@code open_menu} effect, which the
     * game opens once the player's turn is over (D-216, D-243). {@code what} names the call in the log, for a menu Kiln
     * doesn't show yet (said once a class).
     */
    static void show(ServerPlayer player, String what) {
        AbstractContainerMenu opened = player.kiln$openedMenu();
        if (opened == null) {
            return;
        }
        String kind = kind(opened, player);
        if (kind != null) {
            Component title = player.kiln$openedMenuTitle();
            Server.effect("open_menu " + kind + " " + (title != null ? title : title(kind)).kiln$json());
        } else if (UNSHOWN.add(opened.getClass().getName())) {
            Host.send("log", what + " opened a menu (" + opened.getClass().getName() + "), which Kiln doesn't show yet");
        }
    }

    /** The classes of the menus the mods' code opened that Kiln's log named. */
    private static final java.util.Set<String> UNSHOWN = java.util.concurrent.ConcurrentHashMap.newKeySet();

    /** The game's own title of a menu {@code kind}, for one opened without a name. */
    static Component title(String kind) {
        return Component.translatable(kind.equals("ender_chest") ? "container.enderchest" : "container.crafting");
    }
}
