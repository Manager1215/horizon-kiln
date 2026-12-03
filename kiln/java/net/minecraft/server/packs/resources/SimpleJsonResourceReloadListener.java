package net.minecraft.server.packs.resources;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.util.profiling.ProfilerFiller;

/**
 * Kiln's stand-in for {@code SimpleJsonResourceReloadListener} (D-324): the JSON files of a folder, each parsed by a
 * codec; one that doesn't parse is said in Kiln's log and left out, as the game does.
 */
public abstract class SimpleJsonResourceReloadListener<T> extends SimplePreparableReloadListener<Map<Identifier, T>> {
    private final DynamicOps<JsonElement> ops;
    private final Codec<T> codec;
    private final FileToIdConverter converter;

    /** The generated stand-ins' (the game's own listeners, which Kiln doesn't run). */
    protected SimpleJsonResourceReloadListener() {
        this(JsonOps.INSTANCE, null, null);
    }

    protected SimpleJsonResourceReloadListener(Codec<T> codec, FileToIdConverter converter) {
        this(JsonOps.INSTANCE, codec, converter);
    }

    public SimpleJsonResourceReloadListener(DynamicOps<JsonElement> ops, Codec<T> codec, FileToIdConverter converter) {
        this.ops = ops;
        this.codec = codec;
        this.converter = converter;
    }

    @Override
    protected Map<Identifier, T> prepare(ResourceManager resources, ProfilerFiller profiler) {
        Map<Identifier, T> found = new HashMap<>();
        if (codec == null || converter == null) {
            return found;
        }
        converter.listMatchingResources(resources).forEach((file, resource) -> {
            Identifier id = converter.fileToId(file);
            try (Reader reader = resource.openAsReader()) {
                JsonElement json = JsonParser.parseReader(reader);
                codec.parse(ops, json).ifSuccess(value -> found.put(id, value))
                        .ifError(error -> kiln.Reloads.say("Couldn't parse " + file + ": " + error.message()));
            } catch (Exception e) {
                kiln.Reloads.say("Couldn't parse " + file + ": " + e);
            }
        });
        return found;
    }
}
