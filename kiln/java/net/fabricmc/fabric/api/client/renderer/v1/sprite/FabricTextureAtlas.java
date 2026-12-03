// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.client.renderer.v1.sprite;

/** What the Fabric API's renderer adds to the game's TextureAtlas. Horizon keeps the atlases: no sprite finder. */
public interface FabricTextureAtlas {
    default SpriteFinder spriteFinder() {
        kiln.Missing.called("net.fabricmc.fabric.api.client.renderer.v1.sprite.FabricTextureAtlas.spriteFinder");
        return null;
    }
}
