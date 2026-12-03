// Kiln's stand-in for a Fabric API interface the Fabric API injects into a game class (D-346): its names and
// signatures, with simple bodies where Kiln can give the behaviour.

package net.fabricmc.fabric.api.client.rendering.v1;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * What the Fabric API adds to the game's render states: data a mod keeps on a state by its key, as the Fabric API's
 * own (a map per state, set while extracting, read while drawing).
 */
public interface FabricRenderState {
    default <T> T getData(RenderStateDataKey<T> key) {
        Map<RenderStateDataKey<?>, Object> data = Data.of(this, false);
        @SuppressWarnings("unchecked")
        T value = data == null ? null : (T) data.get(key);
        return value;
    }

    default <T> T getDataOrDefault(RenderStateDataKey<T> key, T fallback) {
        T value = getData(key);
        return value != null ? value : fallback;
    }

    default <T> void setData(RenderStateDataKey<T> key, T value) {
        if (value == null) {
            Map<RenderStateDataKey<?>, Object> data = Data.of(this, false);
            if (data != null) {
                data.remove(key);
            }
        } else {
            Data.of(this, true).put(key, value);
        }
    }

    default void clearExtraData() {
        Data.STATES.remove(this);
    }

    /** Kiln's own: each state's data, by the state itself (the Fabric API keeps it in a field its mixin adds). */
    final class Data {
        static final Map<Object, Map<RenderStateDataKey<?>, Object>> STATES = Collections.synchronizedMap(new WeakHashMap<>());

        private Data() {}

        static Map<RenderStateDataKey<?>, Object> of(Object state, boolean make) {
            return make ? STATES.computeIfAbsent(state, s -> Collections.synchronizedMap(new HashMap<>())) : STATES.get(state);
        }
    }
}
