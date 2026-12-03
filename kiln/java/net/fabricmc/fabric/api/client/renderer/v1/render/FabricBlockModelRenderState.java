// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.client.renderer.v1.render;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import org.joml.Matrix4fc;

/** What the Fabric API's renderer adds to a block model's render state. Horizon draws blocks: no mesh. */
public interface FabricBlockModelRenderState {
    default QuadEmitter setupMesh(Matrix4fc transform, boolean cull) {
        kiln.Missing.called("net.fabricmc.fabric.api.client.renderer.v1.render.FabricBlockModelRenderState.setupMesh");
        return null;
    }
}
