// Moved here from the generated stand-ins (D-321): a mod adds one to the render state (TSLat's HUD).

package net.minecraft.client.renderer.state.gui;

/** Kiln's stand-in for {@code GuiTextRenderState}: a line of text to draw, where, in which colour, as the game's. */
public class GuiTextRenderState implements net.minecraft.client.renderer.state.gui.ScreenArea {
    public final net.minecraft.client.gui.Font font;
    public final net.minecraft.util.FormattedCharSequence text;
    public final int x;
    public final int y;
    public final int color;
    public final int backgroundColor;
    public final boolean dropShadow;
    final boolean includeEmpty;
    public org.joml.Matrix3x2fc pose;
    public net.minecraft.client.gui.navigation.ScreenRectangle scissor;
    public net.minecraft.client.gui.Font.PreparedText preparedText;
    public net.minecraft.client.gui.navigation.ScreenRectangle bounds;
    public GuiTextRenderState(net.minecraft.client.gui.Font font, net.minecraft.util.FormattedCharSequence text,
            org.joml.Matrix3x2fc pose, int x, int y, int color, int backgroundColor, boolean dropShadow,
            boolean includeEmpty, net.minecraft.client.gui.navigation.ScreenRectangle scissor) {
        this.font = font;
        this.text = text;
        this.pose = pose;
        this.x = x;
        this.y = y;
        this.color = color;
        this.backgroundColor = backgroundColor;
        this.dropShadow = dropShadow;
        this.includeEmpty = includeEmpty;
        this.scissor = scissor;
    }
    public net.minecraft.client.gui.Font.PreparedText ensurePrepared() { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiTextRenderState.ensurePrepared"); return null; }
    public net.minecraft.client.gui.navigation.ScreenRectangle bounds() { kiln.Missing.called("net.minecraft.client.renderer.state.gui.GuiTextRenderState.bounds"); return new net.minecraft.client.gui.navigation.ScreenRectangle((net.minecraft.client.gui.navigation.ScreenPosition) null, (int) 0, (int) 0); }
    protected GuiTextRenderState() {
        this(null, null, null, 0, 0, 0, 0, false, false, null);
    }
}
