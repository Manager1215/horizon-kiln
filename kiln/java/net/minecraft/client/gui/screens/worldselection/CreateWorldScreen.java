
package net.minecraft.client.gui.screens.worldselection;

/**
 * Kiln's stand-in for {@code CreateWorldScreen}: the members the generator made (names and signatures only), and the
 * one question Horizon asks in Rust (D-305): {@code tryApplyNewDataPacks}, run by Kiln's run before the game with the
 * mods' mixins in it.
 */
public class CreateWorldScreen extends net.minecraft.client.gui.screens.Screen {
    /** Kiln's own: whether the last {@code tryApplyNewDataPacks} asked to confirm experimental features. */
    public static boolean kiln$asked;

    /**
     * Kiln's own: whether the Data Packs screen's Done, with packs that need experimental features, asks to confirm
     * them (the game: when its flag says so); a mod's mixin may say it doesn't.
     */
    public static boolean kiln$asksExperimentalPacks() {
        kiln$asked = false;
        kiln.Gaps.bare(CreateWorldScreen.class).tryApplyNewDataPacks(null, true, null);
        return kiln$asked;
    }

    public static final net.minecraft.resources.Identifier TAB_HEADER_BACKGROUND = net.minecraft.resources.Identifier.withDefaultNamespace("textures/gui/tab_header_background.png");
    public net.minecraft.client.gui.components.tabs.TabManager tabManager;
    public static void openFresh(net.minecraft.client.Minecraft p0, java.lang.Runnable p1) { kiln.Missing.called("net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh"); }
    public net.minecraft.client.gui.screens.worldselection.WorldCreationUiState getUiState() { kiln.Missing.called("net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.getUiState"); return null; }
    private java.nio.file.Path getOrCreateTempDataPackDir() { kiln.Missing.called("net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.getOrCreateTempDataPackDir"); return null; }
    /** The game's: with its flag, a selection that needs experimental features asks to confirm them first. */
    private void tryApplyNewDataPacks(net.minecraft.server.packs.repository.PackRepository p0, boolean p1, java.util.function.Consumer<net.minecraft.world.level.WorldDataConfiguration> p2) { kiln$asked = p1; }
    private void applyNewPackConfig(net.minecraft.server.packs.repository.PackRepository p0, net.minecraft.world.level.WorldDataConfiguration p1, java.util.function.Consumer<net.minecraft.world.level.WorldDataConfiguration> p2) { kiln.Missing.called("net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.applyNewPackConfig"); }
    private com.mojang.datafixers.util.Pair<java.nio.file.Path, net.minecraft.server.packs.repository.PackRepository> getDataPackSelectionSettings(net.minecraft.world.level.WorldDataConfiguration p0) { kiln.Missing.called("net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.getDataPackSelectionSettings"); return null; }
    protected CreateWorldScreen() { super((net.minecraft.network.chat.Component) null); }
    public class GameTab extends net.minecraft.client.gui.components.tabs.GridLayoutTab {
        protected GameTab() { super(); }
    }
    public class WorldTab extends net.minecraft.client.gui.components.tabs.GridLayoutTab {
        protected WorldTab() { super(); }
    }
    public class MoreTab extends net.minecraft.client.gui.components.tabs.GridLayoutTab {
        protected MoreTab() { super(); }
    }
}
