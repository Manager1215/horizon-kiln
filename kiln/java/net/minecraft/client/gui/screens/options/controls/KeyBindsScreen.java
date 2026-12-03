package net.minecraft.client.gui.screens.options.controls;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/**
 * Vanilla's Key Binds page, as the game's: the key mappings by category, each with its key and a reset, and Reset All.
 * The game's own page is Horizon's; Kiln opens this one only where a mod swaps it for its own at {@code
 * Gui.setScreen}'s head (horizon-gaps {@code takeover}, D-335: Controlling's {@code NewKeyBindsScreen} extends it).
 */
public class KeyBindsScreen extends OptionsSubScreen {
    private static final Component TITLE = Component.translatable("controls.keybinds.title");
    public KeyMapping selectedKey;
    public long lastKeySelection;
    private KeyBindsList keyBindsList;
    private Button resetButton;

    public KeyBindsScreen(Screen lastScreen, Options options) {
        super(lastScreen, options, TITLE);
    }

    protected void addContents() {
        keyBindsList = layout.addToContents(new KeyBindsList(this, minecraft));
    }

    protected void addOptions() {}

    protected void addFooter() {
        resetButton = Button.builder(Component.translatable("controls.resetAll"), button -> {
            for (KeyMapping mapping : options.keyMappings) {
                mapping.setKey(mapping.getDefaultKey());
            }
            keyBindsList.resetMappingAndUpdateButtons();
        }).build();
        LinearLayout footer = layout.addToFooter(LinearLayout.horizontal().spacing(8));
        footer.addChild(resetButton);
        footer.addChild(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).build());
    }

    protected void repositionElements() {
        layout.arrangeElements();
        if (keyBindsList != null) {
            keyBindsList.updateSize(width, layout);
        }
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (selectedKey != null) {
            selectedKey.setKey(InputConstants.Type.MOUSE.getOrCreate(event.button()));
            selectedKey = null;
            keyBindsList.resetMappingAndUpdateButtons();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    public boolean keyPressed(KeyEvent event) {
        if (selectedKey != null) {
            selectedKey.setKey(event.isEscape() ? InputConstants.UNKNOWN : InputConstants.getKey(event));
            selectedKey = null;
            lastKeySelection = Util.getMillis();
            keyBindsList.resetMappingAndUpdateButtons();
            return true;
        }
        return super.keyPressed(event);
    }

    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
        boolean changed = false;
        for (KeyMapping mapping : options.keyMappings) {
            if (!mapping.isDefault()) {
                changed = true;
                break;
            }
        }
        if (resetButton != null) {
            resetButton.active = changed;
        }
    }

    protected KeyBindsScreen() {
        this(null, null);
    }
}
