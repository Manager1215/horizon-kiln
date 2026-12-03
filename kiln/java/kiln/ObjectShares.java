package kiln;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import net.fabricmc.loader.api.ObjectShare;

/**
 * Fabric Loader's {@code ObjectShare} (D-270): a map of objects mods hand each other by a key ({@code mod:thing}), and
 * {@code whenAvailable}, a callback for when a key has a value (now, or when it is put).
 */
public final class ObjectShares implements ObjectShare {
    public static final ObjectShares INSTANCE = new ObjectShares();
    private final Map<String, Object> values = new ConcurrentHashMap<>();
    private final Map<String, List<BiConsumer<String, Object>>> waiting = new ConcurrentHashMap<>();

    private ObjectShares() {}

    @Override
    public Object get(String key) {
        return values.get(key);
    }

    @Override
    public void whenAvailable(String key, BiConsumer<String, Object> action) {
        synchronized (this) {
            Object value = values.get(key);
            if (value == null) {
                waiting.computeIfAbsent(key, k -> new CopyOnWriteArrayList<>()).add(action);
                return;
            }
            action.accept(key, value);
        }
    }

    @Override
    public Object put(String key, Object value) {
        Object before;
        List<BiConsumer<String, Object>> actions;
        synchronized (this) {
            before = values.put(key, value);
            actions = before == null ? waiting.remove(key) : null;
        }
        if (actions != null) {
            actions.forEach(a -> a.accept(key, value));
        }
        return before;
    }

    @Override
    public Object putIfAbsent(String key, Object value) {
        synchronized (this) {
            Object before = values.get(key);
            if (before != null) {
                return before;
            }
        }
        put(key, value);
        return null;
    }

    @Override
    public Object remove(String key) {
        return values.remove(key);
    }
}
