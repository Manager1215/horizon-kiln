package net.minecraft.server.permissions;

import net.minecraft.resources.Identifier;

/** Kiln's stand-in for {@code Permission}: what a permission set may grant, an operator level or a named atom. */
public interface Permission {
    /** As the game's: they fail only when a value is read or written (kiln.Constants); Kiln has no command data to read. */
    com.mojang.serialization.Codec<Permission> FULL_CODEC = kiln.Constants.codec("net.minecraft.server.permissions.Permission.FULL_CODEC");
    com.mojang.serialization.Codec<Permission> CODEC = kiln.Constants.codec("net.minecraft.server.permissions.Permission.CODEC");

    /** Granted at {@code level} and above. */
    record HasCommandLevel(PermissionLevel level) implements Permission {
        public static final com.mojang.serialization.MapCodec<HasCommandLevel> MAP_CODEC =
                kiln.Constants.mapCodec("net.minecraft.server.permissions.Permission.HasCommandLevel.MAP_CODEC");
    }

    /** A named permission; a level-based set (all Kiln has) grants none. */
    record Atom(Identifier id) implements Permission {
        public static final com.mojang.serialization.MapCodec<Atom> MAP_CODEC =
                kiln.Constants.mapCodec("net.minecraft.server.permissions.Permission.Atom.MAP_CODEC");

        public static Atom create(String path) {
            return new Atom(Identifier.withDefaultNamespace(path));
        }

        public static Atom create(Identifier id) {
            return new Atom(id);
        }
    }
}
