package kiln;

/**
 * Kiln's entity render dispatcher (D-321): Horizon draws the world's mobs, so Kiln has no model of any; what a mod
 * asks of it is a renderer that fills a mob's render state ({@link NoEntityRenderer}) and draws nothing. TSLat's
 * Entity Status makes its HUD's mob icon from one; the icon is not drawn (the model is Horizon's to draw), the rest
 * of the HUD is.
 */
public final class EntityRenders extends net.minecraft.client.renderer.entity.EntityRenderDispatcher {
    /** The client's one: {@link net.minecraft.client.Minecraft#getEntityRenderDispatcher}. */
    public static final EntityRenders INSTANCE = new EntityRenders();

    private final NoEntityRenderer renderer = new NoEntityRenderer();

    private EntityRenders() {
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends net.minecraft.world.entity.Entity> net.minecraft.client.renderer.entity.EntityRenderer<? super T, ?> getRenderer(
            T entity) {
        return entity == null ? null : (net.minecraft.client.renderer.entity.EntityRenderer<? super T, ?>) (Object) renderer;
    }
}
