package kiln;

/**
 * Kiln's game renderer (D-324): Horizon draws the world, so this one draws nothing; it is there for what the mods read
 * of it, {@link #mainCamera} (Jade's look, a mod's view position), and the frame's state (GameRenderer's, D-357).
 * Its other methods are the generated stand-in's.
 */
public final class GameView extends net.minecraft.client.renderer.GameRenderer {
    private final net.minecraft.client.Camera camera = new net.minecraft.client.Camera();

    /** The camera: at the player's eyes, looking where the player looks. */
    @Override
    public net.minecraft.client.Camera mainCamera() {
        return camera;
    }
}
