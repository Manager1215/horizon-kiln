// Moved here from the generated stand-ins (D-321): a mod drawing on the HUD adds its text and pictures to it.

package net.minecraft.client.renderer.state.gui;

/**
 * Kiln's stand-in for {@code GuiRenderState}: what a screen or the HUD draws this frame. Kiln's canvas ({@link
 * net.minecraft.client.gui.GuiGraphicsExtractor}) keeps its own list of what it draws; a mod that adds a text or a
 * picture to the render state itself (TSLat's Entity Status: its HUD's name and bars) has it drawn by the canvas the
 * state is of, as that canvas's own (D-321).
 */
public class GuiRenderState implements net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState {
    /** Kiln's own: the canvas this state is of, which draws what is added to it. */
    public net.minecraft.client.gui.GuiGraphicsExtractor kiln$canvas;

    private int firstStratumAfterBlur;
    public net.minecraft.client.renderer.state.gui.GuiRenderState.Node current;
    public org.joml.Vector4f clearColorOverride;
    /** The game's: whether the HUD is hidden this frame (F1); Horizon draws its HUD, so Kiln's is shown (D-346). */
    public boolean isHudHidden;
    public GuiRenderState() {  }
    public void nextStratum() { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiRenderState.nextStratum"); }
    public void up() { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiRenderState.up"); }
    public void addItem(net.minecraft.client.renderer.state.gui.GuiItemRenderState p0) { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiRenderState.addItem"); }
    /** A text: drawn by the canvas as its own text, where and in the colour the state says. */
    public void addText(net.minecraft.client.renderer.state.gui.GuiTextRenderState text) {
        if (kiln$canvas != null && text != null) {
            kiln$canvas.kiln$text(text);
        }
    }
    public void addPicturesInPictureState(net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState p0) { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiRenderState.addPicturesInPictureState"); }
    /**
     * A picture: a blit of a sprite's part drawn by the canvas (the sprite the blit's texture coordinates were last
     * asked of, kiln.Sprites); any other element is the game's renderer's and is not drawn.
     */
    public void addGuiElement(net.minecraft.client.renderer.state.gui.GuiElementRenderState element) {
        if (kiln$canvas != null && element instanceof BlitRenderState blit) {
            kiln$canvas.kiln$blit(blit);
        }
    }
    public void addBlitToCurrentLayer(net.minecraft.client.renderer.state.gui.BlitRenderState p0) { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiRenderState.addBlitToCurrentLayer"); }
    public void addGlyphToCurrentLayer(net.minecraft.client.renderer.state.gui.GuiElementRenderState p0) { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiRenderState.addGlyphToCurrentLayer"); }
    public void forEachElement(java.util.function.Consumer<net.minecraft.client.renderer.state.gui.GuiElementRenderState> p0, net.minecraft.client.renderer.state.gui.GuiRenderState.TraverseRange p1) { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiRenderState.forEachElement"); }
    public void forEachItem(java.util.function.Consumer<net.minecraft.client.renderer.state.gui.GuiItemRenderState> p0) { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiRenderState.forEachItem"); }
    public void forEachText(java.util.function.Consumer<net.minecraft.client.renderer.state.gui.GuiTextRenderState> p0) { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiRenderState.forEachText"); }
    public void forEachPictureInPicture(java.util.function.Consumer<net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState> p0) { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiRenderState.forEachPictureInPicture"); }
    public static class Node {
        public net.minecraft.client.renderer.state.gui.GuiRenderState.Node parent;
        public net.minecraft.client.renderer.state.gui.GuiRenderState.Node up;
        public java.util.List<net.minecraft.client.renderer.state.gui.GuiElementRenderState> elementStates;
        public java.util.List<net.minecraft.client.renderer.state.gui.GuiElementRenderState> glyphStates;
        public java.util.List<net.minecraft.client.renderer.state.gui.GuiItemRenderState> itemStates;
        public java.util.List<net.minecraft.client.renderer.state.gui.GuiTextRenderState> textStates;
        public java.util.List<net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState> picturesInPictureStates;
        public Node(net.minecraft.client.renderer.state.gui.GuiRenderState.Node p0) {  }
        public void addGuiElement(net.minecraft.client.renderer.state.gui.GuiElementRenderState p0) { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiRenderState.Node.addGuiElement"); }
        protected Node() {  }
    }
    public static enum TraverseRange {
        ALL, BEFORE_BLUR, AFTER_BLUR;
    }
}
