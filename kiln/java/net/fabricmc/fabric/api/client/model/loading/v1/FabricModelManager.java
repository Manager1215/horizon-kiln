// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.client.model.loading.v1;

/** What the Fabric API's model loading adds to the game's ModelManager. Horizon bakes the models: no extra ones. */
public interface FabricModelManager {
    default <T> T getModel(ExtraModelKey<T> key) {
        kiln.Missing.called("net.fabricmc.fabric.api.client.model.loading.v1.FabricModelManager.getModel");
        return null;
    }
}
