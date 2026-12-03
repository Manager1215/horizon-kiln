package com.terraformersmc.modmenu.api;

/** Kiln's stand-in for Mod Menu's {@code UpdateChecker}, as its API has it (D-353). */
public interface UpdateChecker {
    UpdateInfo checkForUpdates();
}
