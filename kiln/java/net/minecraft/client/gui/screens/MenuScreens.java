package net.minecraft.client.gui.screens;

/**
 * Kiln's stand-in for {@code MenuScreens}: the screens mods register for their menu types, which Kiln's client makes
 * when the server opens one of those menus ({@code kiln.ModMenus}, D-330). The game's own menus are Horizon's.
 */
public class MenuScreens {
    private static final java.util.Map<net.minecraft.world.inventory.MenuType<?>, ScreenConstructor<?, ?>> SCREENS =
            new java.util.concurrent.ConcurrentHashMap<>();

    public MenuScreens() {}

    public static <M extends net.minecraft.world.inventory.AbstractContainerMenu, U extends Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<M>> void register(
            net.minecraft.world.inventory.MenuType<? extends M> type, ScreenConstructor<M, U> constructor) {
        if (type != null && constructor != null) {
            SCREENS.put(type, constructor);
        }
    }

    /** Kiln's own: whether a mod registered a screen for {@code type}. */
    public static boolean kiln$has(net.minecraft.world.inventory.MenuType<?> type) {
        return type != null && SCREENS.containsKey(type);
    }

    /** Kiln's own: the screen registered for {@code menu}'s type, made for it; null when there is none. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Screen kiln$create(net.minecraft.world.inventory.AbstractContainerMenu menu,
            net.minecraft.world.entity.player.Inventory inventory, net.minecraft.network.chat.Component title) {
        ScreenConstructor constructor = SCREENS.get(menu.getType());
        return constructor == null ? null : (Screen) constructor.create(menu, inventory, title);
    }

    public static interface ScreenConstructor<T extends net.minecraft.world.inventory.AbstractContainerMenu, U extends Screen & net.minecraft.client.gui.screens.inventory.MenuAccess<T>> {
        U create(T menu, net.minecraft.world.entity.player.Inventory inventory, net.minecraft.network.chat.Component title);
    }
}
