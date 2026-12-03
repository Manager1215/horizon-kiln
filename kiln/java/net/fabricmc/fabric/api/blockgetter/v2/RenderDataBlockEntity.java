// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.blockgetter.v2;

/** What the Fabric API adds to the game's BlockEntity: the data its renderer reads, none unless a mod's entity says. */
public interface RenderDataBlockEntity {
    default Object getRenderData() {
        return null;
    }
}
