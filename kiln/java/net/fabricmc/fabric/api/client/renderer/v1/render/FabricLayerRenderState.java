// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.client.renderer.v1.render;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;

/** What the Fabric API's renderer adds to an item's layer render state. Horizon draws items: no emitter. */
public interface FabricLayerRenderState {
    default QuadEmitter emitter() {
        kiln.Missing.called("net.fabricmc.fabric.api.client.renderer.v1.render.FabricLayerRenderState.emitter");
        return null;
    }
}
