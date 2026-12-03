package net.minecraft.client.gui.screens.worldselection;

import com.mojang.serialization.Lifecycle;

/**
 * Kiln's stand-in for {@code WorldOpenFlows}: the members the generator made (names and signatures only), and the two
 * questions Horizon asks in Rust (D-305), run by Kiln's run before the game with the mods' mixins in them.
 */
public class WorldOpenFlows {
    public WorldOpenFlows(net.minecraft.client.Minecraft p0, net.minecraft.world.level.storage.LevelStorageSource p1) {  }
    public net.minecraft.server.WorldStem loadWorldStem(net.minecraft.world.level.storage.LevelStorageSource.LevelStorageAccess p0, com.mojang.serialization.Dynamic<?> p1, boolean p2, net.minecraft.server.packs.repository.PackRepository p3) { kiln.Missing.called("net.minecraft.client.gui.screens.worldselection.WorldOpenFlows.loadWorldStem"); return new net.minecraft.server.WorldStem((net.minecraft.server.packs.resources.CloseableResourceManager) null, (net.minecraft.server.ReloadableServerResources) null, (net.minecraft.core.LayeredRegistryAccess) null, (net.minecraft.world.level.storage.LevelDataAndDimensions.WorldDataAndGenSettings) null); }
    public void openWorld(java.lang.String p0, java.lang.Runnable p1) { kiln.Missing.called("net.minecraft.client.gui.screens.worldselection.WorldOpenFlows.openWorld"); }
    protected WorldOpenFlows() {  }

    /** Kiln's own: whether the last question method asked (a backup before an experimental world, a confirm). */
    public static boolean kiln$asked;

    /**
     * Kiln's own: whether opening a world whose generation is experimental asks for a backup first (the game: it
     * does); a mod's mixin may say it doesn't.
     */
    public static boolean kiln$asksUnstable() {
        kiln$asked = false;
        new WorldOpenFlows().openWorldCheckWorldStemCompatibility(false, true);
        return kiln$asked;
    }

    /**
     * The game's, as far as its question goes: a world of customized or experimental generation asks for a backup
     * before it opens. Its local {@code unstable} is the one mods change (Kiln's classes keep their local names).
     */
    private void openWorldCheckWorldStemCompatibility(boolean customized, boolean experimental) {
        boolean unstable = experimental;
        kiln$asked = customized || unstable;
    }

    /**
     * The game's, as far as its question goes: a world created with settings that aren't stable asks to confirm them,
     * unless told to skip the warnings; otherwise it goes on at once.
     */
    public static void confirmWorldCreation(net.minecraft.client.Minecraft minecraft, CreateWorldScreen screen,
            Lifecycle lifecycle, Runnable onConfirm, boolean skipWarnings) {
        kiln$asked = !skipWarnings && lifecycle != Lifecycle.stable();
        if (!kiln$asked && onConfirm != null) {
            onConfirm.run();
        }
    }
}
