package kiln;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

/**
 * A mod's menu that a screen of its own shows (D-330: Waystones' list of waystones, which has no slots for the game to
 * show). The server's menu is the mod's, made as the mod's code opened it; the client makes its own menu of the same
 * type (Fabric's extended types with the server's opening data, the object itself: Kiln's sides are one process) and
 * the screen the mod registered for it ({@code MenuScreens.register}), and shows that screen as any Java screen. While
 * it shows, the server's menu is the player's {@code containerMenu} in the calls of the player's messages, so the
 * mod's handlers find it (a waystone chosen in the list). Single player only: the window's player is the one served.
 */
public final class ModMenus {
    private record Opened(UUID player, AbstractContainerMenu server, Object data, Component title) {}

    /** Opened by the server's calls, for the client's next tick. */
    private static final ConcurrentLinkedQueue<Opened> PENDING = new ConcurrentLinkedQueue<>();
    /** The server's menu of each player whose screen of it shows. */
    private static final Map<UUID, AbstractContainerMenu> OPEN = new ConcurrentHashMap<>();
    /** The screen the client shows for a mod's menu, while it does. */
    private static Screen shown;
    private static UUID shownFor;

    private ModMenus() {}

    /**
     * The server's side: whether the menu {@code player}'s call opened is a mod's with a screen of its own, which
     * Kiln's client then shows (and the game opens nothing). A menu with slots stays the game's slot grid (Tech
     * Reborn's machines register screens too, and the game shows their slots).
     */
    static boolean opened(ServerPlayer player) {
        AbstractContainerMenu menu = player.kiln$openedMenu();
        if (menu == null || !menu.slots.isEmpty() || !MenuScreens.kiln$has(menu.getType())) {
            return false;
        }
        PENDING.add(new Opened(player.getUUID(), menu, player.kiln$openedData, player.kiln$openedMenuTitle()));
        return true;
    }

    /** The server's side: the player's message comes while their screen of a mod's menu shows: that menu is theirs. */
    static void attach(ServerPlayer player) {
        AbstractContainerMenu menu = OPEN.get(player.getUUID());
        if (menu != null) {
            player.containerMenu = menu;
        }
    }

    /** The client's tick: a menu the server opened is shown; a screen of one that was left closes its menu. */
    static void show(Minecraft mc) {
        if (shown != null && mc.gui.screen() != shown) {
            // Left: the server's menu is no longer the player's (its removal needs the server's player, which no
            // call has now; Waystones' menus keep nothing to give back).
            OPEN.remove(shownFor);
            shown = null;
        }
        Opened opened;
        while ((opened = PENDING.poll()) != null) {
            if (mc.player == null || !mc.player.getUUID().equals(opened.player())) {
                continue;
            }
            try {
                AbstractContainerMenu client = client(opened, mc);
                Screen screen = client == null ? null
                        : MenuScreens.kiln$create(client, mc.player.getInventory(), opened.title() != null
                                ? opened.title() : Component.empty());
                if (screen == null) {
                    Native.log("a mod's menu of " + opened.server().getType() + " has no client menu or screen");
                    continue;
                }
                mc.player.containerMenu = client;
                OPEN.put(opened.player(), opened.server());
                mc.gui.setScreen(screen);
                shown = screen;
                shownFor = opened.player();
            } catch (RuntimeException | LinkageError e) {
                Native.log("a mod's menu screen of " + opened.server().getType() + " threw: " + e);
            }
        }
    }

    /** The client's menu of the server's type: an extended type's with the opening data, else the type's own. */
    private static AbstractContainerMenu client(Opened opened, Minecraft mc) {
        MenuType<?> type = opened.server().getType();
        int id = opened.server().containerId;
        if (type instanceof net.fabricmc.fabric.api.menu.v1.ExtendedMenuType<?, ?> extended) {
            return extended.kiln$create(id, mc.player.getInventory(), opened.data());
        }
        return type.create(id, mc.player.getInventory());
    }
}
