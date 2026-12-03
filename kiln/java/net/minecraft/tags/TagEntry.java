package net.minecraft.tags;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Collection;
import java.util.function.Consumer;
import net.minecraft.resources.Identifier;

/**
 * Kiln's stand-in for {@code TagEntry}: one line of a tag file, an element ({@code minecraft:stone}) or a tag
 * ({@code #minecraft:logs}), required or optional (D-254).
 */
public class TagEntry {
    /** A line as a tag file writes it in its short form: {@code #} before a tag's id. */
    public static final Codec<TagEntry> CODEC = Codec.STRING.comapFlatMap(TagEntry::read, TagEntry::toString);
    public Identifier id;
    public boolean tag;
    public boolean required;

    public TagEntry(Identifier id, boolean tag, boolean required) {
        this.id = id;
        this.tag = tag;
        this.required = required;
    }

    protected TagEntry() {}

    private static DataResult<TagEntry> read(String line) {
        boolean tag = line.startsWith("#");
        Identifier id = Identifier.tryParse(tag ? line.substring(1) : line);
        return id == null ? DataResult.error(() -> "Not a valid tag entry: " + line)
                : DataResult.success(new TagEntry(id, tag, true));
    }

    public static TagEntry element(Identifier id) {
        return new TagEntry(id, false, true);
    }

    public static TagEntry optionalElement(Identifier id) {
        return new TagEntry(id, false, false);
    }

    public static TagEntry tag(Identifier id) {
        return new TagEntry(id, true, true);
    }

    public static TagEntry optionalTag(Identifier id) {
        return new TagEntry(id, true, false);
    }

    public Identifier getId() {
        return id;
    }

    public boolean isRequired() {
        return required;
    }

    public boolean isTag() {
        return tag;
    }

    /** What the line names, given to {@code out}; false when a required one isn't there. */
    public <T> boolean build(Lookup<T> lookup, Consumer<T> out) {
        if (tag) {
            Collection<T> all = lookup.tag(id);
            if (all == null) {
                return !required;
            }
            all.forEach(out);
        } else {
            T one = lookup.element(id, required);
            if (one == null) {
                return !required;
            }
            out.accept(one);
        }
        return true;
    }

    @Override
    public String toString() {
        String line = (tag ? "#" : "") + id;
        return required ? line : line + "?";
    }

    public static interface Lookup<T> {
        T element(Identifier id, boolean required);

        Collection<T> tag(Identifier id);
    }
}
