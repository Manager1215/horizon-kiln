package net.fabricmc.fabric.api.menu.v1;

/**
 * Kiln's stand-in for Fabric's {@code ExtendedMenuType}: a mod's menu type whose client menu is made with the data the
 * server's provider gives as it opens ({@code ExtendedMenuProvider.getScreenOpeningData}). Kiln's sides are one process,
 * so the data reaches the client as the object itself (D-330).
 */
public class ExtendedMenuType<T extends net.minecraft.world.inventory.AbstractContainerMenu, D> extends net.minecraft.world.inventory.MenuType<T> {
    private final ExtendedFactory<T, D> factory;

    public ExtendedMenuType(ExtendedFactory<T, D> factory,
            net.minecraft.network.codec.StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf, D> codec) {
        super();
        this.factory = factory;
    }

    protected ExtendedMenuType() {
        super();
        this.factory = null;
    }

    /** Kiln's own: the client's menu, made with the server's opening data. */
    @SuppressWarnings("unchecked")
    public T kiln$create(int containerId, net.minecraft.world.entity.player.Inventory inventory, Object data) {
        return factory == null ? null : factory.create(containerId, inventory, (D) data);
    }

    public static interface ExtendedFactory<T extends net.minecraft.world.inventory.AbstractContainerMenu, D> {
        T create(int containerId, net.minecraft.world.entity.player.Inventory inventory, D data);
    }
}
