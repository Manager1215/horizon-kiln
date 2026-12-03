package com.mojang.blaze3d.platform;

import java.util.OptionalInt;

/** Kiln's stand-in for {@code DisplayData}: the window's size the game was started with (part of its GameConfig, D-319). */
public record DisplayData(int width, int height, OptionalInt fullscreenWidth, OptionalInt fullscreenHeight,
        boolean isFullscreen) {
}
