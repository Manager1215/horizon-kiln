package com.terraformersmc.modmenu.api;

import net.minecraft.network.chat.Component;

/** Kiln's stand-in for Mod Menu's {@code UpdateInfo}, as its API has it (D-353). */
public interface UpdateInfo {
    boolean isUpdateAvailable();

    default Component getUpdateMessage() {
        return null;
    }

    String getDownloadLink();

    UpdateChannel getUpdateChannel();
}
