// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.client.renderer.v1.model;

import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.core.Direction;

/** What the Fabric API's renderer adds to the game's BlockStateModelPart. Horizon draws the world: the quads go nowhere. */
public interface FabricBlockStateModelPart {
    default void emitQuads(QuadEmitter emitter, Predicate<Direction> cullTest) {
        kiln.Missing.called("net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModelPart.emitQuads");
    }
}
