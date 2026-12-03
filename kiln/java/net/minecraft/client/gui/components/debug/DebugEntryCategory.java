package net.minecraft.client.gui.components.debug;

import net.minecraft.network.chat.Component;

/**
 * Kiln's stand-in for {@code DebugEntryCategory}: the heading a debug screen entry is listed under, which mods make
 * their own of (Better Block Entities, D-264). Horizon's debug screen shows the game's own entries.
 */
public record DebugEntryCategory(Component label, float sortKey) {}
