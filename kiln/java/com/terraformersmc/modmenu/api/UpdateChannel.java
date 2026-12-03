package com.terraformersmc.modmenu.api;

/** Kiln's stand-in for Mod Menu's {@code UpdateChannel}, as its API has it (D-353). */
public enum UpdateChannel {
    ALPHA,
    BETA,
    RELEASE;

    /** The channel the player chose in Mod Menu's config, when Mod Menu is there; else releases. */
    public static UpdateChannel getUserPreference() {
        try {
            Class<?> c = Class.forName("com.terraformersmc.modmenu.config.ModMenuConfig", true,
                    kiln.Loader.class.getClassLoader());
            Object option = c.getField("UPDATE_CHANNEL").get(null);
            Object value = option.getClass().getMethod("getValue").invoke(option);
            return value instanceof UpdateChannel u ? u : RELEASE;
        } catch (ReflectiveOperationException | LinkageError e) {
            return RELEASE;
        }
    }
}
