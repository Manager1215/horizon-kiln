package net.fabricmc.loader.api.metadata;

import net.fabricmc.loader.api.Version;

/** Kiln's stand-in for Fabric Loader's {@code ModMetadata}: what a mod's fabric.mod.json says of it. */
public interface ModMetadata {
    String getId();

    Version getVersion();

    String getName();

    String getDescription();

    /** The mod's icon in the jar for a size, as its fabric.mod.json names it; none for the mods Kiln stands in for. */
    default java.util.Optional<String> getIconPath(int size) {
        return java.util.Optional.empty();
    }
    /*
     * The rest of a fabric.mod.json (D-253): empty where the file hasn't it, never null, as in Fabric. Kiln's own
     * containers (kiln.Mods) fill them from the file.
     */
    default String getType() {
        return "fabric";
    }

    default java.util.Collection<String> getProvides() {
        return java.util.List.of();
    }

    default ModEnvironment getEnvironment() {
        return ModEnvironment.UNIVERSAL;
    }

    default java.util.Collection<ModDependency> getDependencies() {
        return java.util.List.of();
    }

    default java.util.Collection<Person> getAuthors() {
        return java.util.List.of();
    }

    default java.util.Collection<Person> getContributors() {
        return java.util.List.of();
    }

    default ContactInformation getContact() {
        return ContactInformation.EMPTY;
    }

    default java.util.Collection<String> getLicense() {
        return java.util.List.of();
    }

    default boolean containsCustomValue(String key) {
        return getCustomValues().containsKey(key);
    }

    default CustomValue getCustomValue(String key) {
        return getCustomValues().get(key);
    }

    default java.util.Map<String, CustomValue> getCustomValues() {
        return java.util.Map.of();
    }
}
