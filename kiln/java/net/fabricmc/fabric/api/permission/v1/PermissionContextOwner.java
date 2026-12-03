package net.fabricmc.fabric.api.permission.v1;

import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSet;

/**
 * Kiln's stand-in for Fabric's {@code PermissionContextOwner}, which the Fabric API adds to {@code Entity} and
 * {@code CommandSourceStack}: a permission asked by name. Kiln has no permission mod to ask, so a name has no answer
 * ({@link TriState#DEFAULT}) and the check falls back as under Fabric without one: to the given value, or to the
 * owner's operator level ({@link #kiln$permissions}). Simple Voice Chat asks its players' listen and speak
 * permissions this way.
 */
public interface PermissionContextOwner {
    default PermissionContext getPermissionContext() {
        kiln.Missing.called("net.fabricmc.fabric.api.permission.v1.PermissionContextOwner.getPermissionContext");
        return null;
    }

    default TriState checkPermission(Identifier permission) {
        return TriState.DEFAULT;
    }

    default boolean checkPermission(Identifier permission, boolean fallback) {
        TriState state = checkPermission(permission);
        return state == TriState.DEFAULT ? fallback : state == TriState.TRUE;
    }

    default boolean checkPermission(Identifier permission, PermissionLevel fallback) {
        TriState state = checkPermission(permission);
        return state == TriState.DEFAULT
                ? kiln$permissions().hasPermission(new Permission.HasCommandLevel(fallback))
                : state == TriState.TRUE;
    }

    /** No value: no provider decides it (the asker falls back, as WorldEdit to operators; D-317). */
    default <T> T checkPermission(PermissionNode<T> node) {
        return null;
    }

    default <T> T checkPermission(PermissionNode<T> node, T fallback) {
        return fallback;
    }

    /** Kiln's own: the owner's permissions, an operator level; everyone's (level 0) unless the owner says. */
    default PermissionSet kiln$permissions() {
        return LevelBasedPermissionSet.ALL;
    }
}
