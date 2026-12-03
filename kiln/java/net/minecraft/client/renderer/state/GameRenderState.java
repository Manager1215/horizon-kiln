package net.minecraft.client.renderer.state;

/** Kiln's stand-in (D-324): Horizon draws the frame; this one holds the states mods read (Jade reads the light map's). */
public class GameRenderState implements net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState {
    public net.minecraft.client.renderer.state.level.LevelRenderState levelRenderState;
    public net.minecraft.client.renderer.state.gui.GuiRenderState guiRenderState;
    public net.minecraft.client.renderer.state.OptionsRenderState optionsRenderState;
    public net.minecraft.client.renderer.state.WindowRenderState windowRenderState;
    public net.minecraft.client.renderer.state.LightmapRenderState lightmapRenderState = new net.minecraft.client.renderer.state.LightmapRenderState();
    public boolean shouldRenderLevel;
    public GameRenderState() {  }
}
