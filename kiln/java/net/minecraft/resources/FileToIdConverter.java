package net.minecraft.resources;

import java.util.List;
import java.util.Map;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Kiln's stand-in for {@code FileToIdConverter} (D-324): the files of a folder with an extension, and the ids they
 * stand for, as the game maps them ({@code assets/ns/themes/x.json} is {@code ns:x} under {@code themes}).
 */
public record FileToIdConverter(String prefix, String extension) {
    public static FileToIdConverter json(String prefix) {
        return new FileToIdConverter(prefix, ".json");
    }

    public static FileToIdConverter registry(ResourceKey<? extends net.minecraft.core.Registry<?>> registry) {
        Identifier id = registry.identifier();
        return json("minecraft".equals(id.getNamespace()) ? id.getPath() : id.getNamespace() + "/" + id.getPath());
    }

    public Identifier idToFile(Identifier id) {
        return id.withPath(prefix + "/" + id.getPath() + extension);
    }

    public Identifier fileToId(Identifier file) {
        String path = file.getPath();
        return file.withPath(path.substring(prefix.length() + 1, path.length() - extension.length()));
    }

    public Map<Identifier, Resource> listMatchingResources(ResourceManager resources) {
        return resources.listResources(prefix, id -> id.getPath().endsWith(extension));
    }

    public Map<Identifier, List<Resource>> listMatchingResourceStacks(ResourceManager resources) {
        return resources.listResourceStacks(prefix, id -> id.getPath().endsWith(extension));
    }
}
