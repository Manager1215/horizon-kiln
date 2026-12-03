// Kiln's stand-in (D-352): one advancement on the advancements screen, as vanilla's widget is shaped (its fields, which
// Paginated Advancements' accessor reads, and its drawing), laid out at its node's place in Kiln's tree (D-333).

package net.minecraft.client.gui.screens.advancements;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementNode;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

public class AdvancementWidget {
    /** The widest a title's line may be, in GUI pixels. */
    private static final int TITLE_WIDTH = 163;
    /** A frame's size and the grid a node's place is measured in. */
    private static final int FRAME = 26;
    private static final int COLUMN = 28;
    private static final int ROW = 27;

    private AdvancementNode advancementNode;
    private DisplayInfo display;
    private ItemStack icon;
    private List<FormattedCharSequence> titleLines;
    private int width;
    private List<FormattedCharSequence> description;
    private final Minecraft minecraft;
    private AdvancementWidget parent;
    private List<AdvancementWidget> children = new ArrayList<>();
    private AdvancementProgress progress;
    private int x;
    private int y;

    public AdvancementWidget(Minecraft minecraft, AdvancementNode node, DisplayInfo display) {
        this.minecraft = minecraft;
        this.advancementNode = node;
        this.display = display;
        this.icon = display != null && display.icon() != null ? display.icon().create() : ItemStack.EMPTY;
        Font font = minecraft.font;
        Component title = display != null ? display.title() : Component.empty();
        this.titleLines = font.split(title, TITLE_WIDTH);
        this.x = node != null ? (int) Math.floor(node.x() * COLUMN) : 0;
        this.y = node != null ? (int) Math.floor(node.y() * ROW) : 0;
        int titleWidth = 0;
        for (FormattedCharSequence line : titleLines) {
            titleWidth = Math.max(titleWidth, font.width(line));
        }
        int textWidth = Math.max(titleWidth, getMaxProgressWidth());
        this.width = 29 + textWidth + 3 + 5;
        Component text = display != null ? display.description() : Component.empty();
        Style style = display != null && display.type() != null
                ? Style.EMPTY.withColor(display.type().getChatColor()) : Style.EMPTY;
        this.description = Language.getInstance().getVisualOrder(
                findOptimalLines(ComponentUtils.mergeStyles(text.copy(), style), textWidth));
        for (FormattedCharSequence line : description) {
            this.width = Math.max(this.width, font.width(line) + 29 + 3 + 5);
        }
    }

    /** The widest a progress text ("3/10") can be for its requirements. */
    public int getMaxProgressWidth() {
        int count = advancementNode != null && advancementNode.advancement() != null
                && advancementNode.advancement().requirements() != null
                ? advancementNode.advancement().requirements().size() : 0;
        if (count <= 1) {
            return 0;
        }
        Font font = minecraft.font;
        int digits = String.valueOf(count).length();
        return font.width("  ") + font.width("0") * digits * 2 + font.width("/");
    }

    /**
     * The text broken into lines no wider than {@code width}, or the fewest lines a little wider when that would leave
     * a word alone on its last line: Kiln's own balance, the widths tried from {@code width} up in steps.
     */
    private List<FormattedText> findOptimalLines(Component text, int width) {
        net.minecraft.client.StringSplitter splitter = minecraft.font.getSplitter();
        List<FormattedText> best = null;
        for (int w : new int[] {width, width + 10, width + 20, width + 30, width + 40}) {
            List<FormattedText> lines = splitter.splitLines(text, Math.max(1, w), Style.EMPTY);
            if (best == null || lines.size() < best.size()) {
                best = lines;
            }
        }
        return best == null ? List.of() : best;
    }

    /** The widget of {@code node}'s nearest shown ancestor in {@code tab}. */
    private static AdvancementWidget parentIn(AdvancementTab tab, AdvancementNode node) {
        for (AdvancementNode at = node.parent(); at != null; at = at.parent()) {
            AdvancementWidget widget = tab.getWidget(at.holder());
            if (widget != null) {
                return widget;
            }
        }
        return null;
    }

    /** The widget a tab shows for {@code node}, as vanilla's tab makes them. */
    public static AdvancementWidget createWidget(Minecraft minecraft, AdvancementNode node) {
        DisplayInfo display = node.advancement() != null && node.advancement().display() != null
                ? node.advancement().display().orElse(null) : null;
        return display == null ? null : new AdvancementWidget(minecraft, node, display);
    }

    /** The lines to each child, drawn twice: dark and wide below ({@code inner} false), light and thin above. */
    public void extractConnectivity(GuiGraphicsExtractor graphics, int xo, int yo, boolean inner) {
        if (parent != null) {
            int fromX = xo + parent.x + 13;
            int midX = xo + parent.x + FRAME + 4;
            int fromY = yo + parent.y + 13;
            int toX = xo + x + 13;
            int toY = yo + y + 13;
            int color = inner ? 0xFFFFFFFF : 0xFF000000;
            if (inner) {
                graphics.fill(midX, fromY, toX, fromY + 1, color);
                graphics.fill(Math.min(midX, fromX), fromY, Math.max(midX, fromX), fromY + 1, color);
                graphics.fill(midX, Math.min(fromY, toY), midX + 1, Math.max(fromY, toY) + 1, color);
                graphics.fill(midX, toY, toX, toY + 1, color);
            } else {
                graphics.fill(Math.min(midX, fromX), fromY - 1, Math.max(midX, fromX) + 1, fromY + 2, color);
                graphics.fill(midX - 1, Math.min(fromY, toY) - 1, midX + 2, Math.max(fromY, toY) + 2, color);
                graphics.fill(midX - 1, toY - 1, toX, toY + 2, color);
            }
        }
        for (AdvancementWidget child : children) {
            child.extractConnectivity(graphics, xo, yo, inner);
        }
    }

    /** Its frame and icon, then its children's. */
    public void extractRenderState(GuiGraphicsExtractor graphics, int xo, int yo) {
        if (display != null && (!display.hidden() || progress != null && progress.isDone())) {
            float percent = progress == null ? 0.0F : progress.getPercent();
            AdvancementWidgetType type = percent >= 1.0F ? AdvancementWidgetType.OBTAINED : AdvancementWidgetType.UNOBTAINED;
            graphics.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                    type.frameSprite(display.type()), xo + x + 3, yo + y, FRAME, FRAME);
            graphics.fakeItem(icon, xo + x + 8, yo + y + 5);
        }
        for (AdvancementWidget child : children) {
            child.extractRenderState(graphics, xo, yo);
        }
    }

    public int getWidth() {
        return width;
    }

    public void setProgress(AdvancementProgress progress) {
        this.progress = progress;
    }

    public void addChild(AdvancementWidget widget) {
        children.add(widget);
    }

    /** The box under the pointer: its title and progress over a bar, its description below, as the screen draws it. */
    public void extractHover(GuiGraphicsExtractor graphics, int xo, int yo, float fade, int left, int top, int unused) {
        Font font = minecraft.font;
        boolean done = progress != null && progress.isDone();
        AdvancementWidgetType type = done ? AdvancementWidgetType.OBTAINED : AdvancementWidgetType.UNOBTAINED;
        int boxX = xo + x;
        int boxY = yo + y;
        int lines = titleLines.size() + description.size();
        int height = 32 + Math.max(0, lines - 1) * font.lineHeight;
        graphics.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, type.boxSprite(), boxX, boxY,
                width, height);
        int textY = boxY + 9;
        extractMultilineText(graphics, titleLines, boxX + 32, textY, 0xFFFFFFFF);
        Component shown = progress != null ? progress.getProgressText() : null;
        if (shown != null) {
            graphics.text(font, shown, boxX + width - font.width(shown) - 5, textY, 0xFFFFFFFF);
        }
        extractMultilineText(graphics, description, boxX + 32, textY + titleLines.size() * font.lineHeight + 4,
                0xFFAAAAAA);
        graphics.blitSprite(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,
                type.frameSprite(display.type()), boxX + 3, boxY, FRAME, FRAME);
        graphics.fakeItem(icon, boxX + 8, boxY + 5);
    }

    public void extractMultilineText(GuiGraphicsExtractor graphics, List<FormattedCharSequence> lines, int x, int y,
            int color) {
        Font font = minecraft.font;
        for (int i = 0; i < lines.size(); i++) {
            graphics.text(font, lines.get(i), x, y + i * font.lineHeight, color, false);
        }
    }

    /** Whether the pointer at (mouseX, mouseY) is on its frame, drawn from (xo, yo). */
    public boolean isMouseOver(int xo, int yo, int mouseX, int mouseY) {
        if (display == null || display.hidden() && (progress == null || !progress.isDone())) {
            return false;
        }
        int left = xo + x;
        int top = yo + y;
        return mouseX >= left && mouseX <= left + FRAME && mouseY >= top && mouseY <= top + FRAME;
    }

    /** Joins the widget of its nearest shown ancestor in {@code tab}. */
    public void attachToParent(AdvancementTab tab) {
        if (parent == null && advancementNode != null) {
            parent = parentIn(tab, advancementNode);
            if (parent != null) {
                parent.addChild(this);
            }
        }
    }

    public int getY() {
        return y;
    }

    public int getX() {
        return x;
    }

    protected AdvancementWidget() {
        this.minecraft = Minecraft.getInstance();
        this.titleLines = List.of();
        this.description = List.of();
    }
}
