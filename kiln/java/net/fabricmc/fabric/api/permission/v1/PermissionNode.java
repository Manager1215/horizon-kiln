package net.fabricmc.fabric.api.permission.v1;

import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for Fabric's {@code PermissionNode}: a named permission and the type of its value. Kiln has no
 * permission provider, so no node has a value of its own: the owner's check gives the asker's fallback (D-317).
 */
public interface PermissionNode<T> {
    /** A yes-or-no permission, as Fabric's. */
    static PermissionNode<Boolean> of(Identifier key) {
        return of(key, Codec.BOOL);
    }

    /** A permission whose value {@code codec} reads. */
    static <T> PermissionNode<T> of(Identifier key, Codec<T> codec) {
        return new Simple<>(key, codec);
    }

    @SuppressWarnings("unchecked")
    default T cast(Object value) {
        return (T) value;
    }

    Identifier key();

    Codec<T> codec();

    /** Kiln's own: a node as {@link #of} makes it. */
    record Simple<T>(Identifier key, Codec<T> codec) implements PermissionNode<T> {}
}
