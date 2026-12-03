package net.fabricmc.loader.api.metadata;

/** Kiln's stand-in for Fabric Loader's {@code ContactInformation}: a mod's or person's {@code contact} (D-253). */
public interface ContactInformation {
    /** No contact: what a fabric.mod.json without one gives. */
    ContactInformation EMPTY = new ContactInformation() {
        @Override
        public java.util.Optional<String> get(String key) {
            return java.util.Optional.empty();
        }

        @Override
        public java.util.Map<String, String> asMap() {
            return java.util.Map.of();
        }
    };

    java.util.Optional<String> get(String key);

    java.util.Map<String, String> asMap();
}
