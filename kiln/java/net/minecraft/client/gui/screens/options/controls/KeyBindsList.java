package net.minecraft.client.gui.screens.options.controls;

import java.util.Arrays;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Vanilla's list of the Key Binds page: a category's name, then each of its key mappings with the button that sets its
 * key and a reset, in the game's order (D-335; a mod's list extends it and puts entries of its own in).
 */
public class KeyBindsList extends ContainerObjectSelectionList<KeyBindsList.Entry> {
    private static final int ITEM_HEIGHT = 20;
    final KeyBindsScreen keyBindsScreen;
    private int maxNameWidth;

    public KeyBindsList(KeyBindsScreen keyBindsScreen, Minecraft minecraft) {
        super(minecraft, keyBindsScreen.width, keyBindsScreen.layout.getContentHeight(),
                keyBindsScreen.layout.getHeaderHeight(), ITEM_HEIGHT);
        this.keyBindsScreen = keyBindsScreen;
        KeyMapping[] mappings = minecraft.options.keyMappings.clone();
        Arrays.sort(mappings);
        KeyMapping.Category last = null;
        for (KeyMapping mapping : mappings) {
            KeyMapping.Category category = mapping.getCategory();
            if (!category.equals(last)) {
                last = category;
                addEntry(new CategoryEntry(category));
            }
            Component name = Component.translatable(mapping.getName());
            maxNameWidth = Math.max(maxNameWidth, minecraft.font.width(name));
            addEntry(new KeyEntry(mapping, name));
        }
    }

    public void resetMappingAndUpdateButtons() {
        KeyMapping.resetMapping();
        refreshEntries();
    }

    public void refreshEntries() {
        children().forEach(Entry::refreshEntry);
    }

    public int getRowWidth() {
        return 340;
    }

    protected KeyBindsList() {
        super(null, 0, 0, 0, ITEM_HEIGHT);
        this.keyBindsScreen = null;
    }

    /** A category's name across the list. */
    public class CategoryEntry extends Entry {
        private final Component name;
        private final int width;

        public CategoryEntry(KeyMapping.Category category) {
            this.name = category.label();
            this.width = KeyBindsList.this.minecraft.font.width(name);
        }

        public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered,
                float partialTick) {
            graphics.text(KeyBindsList.this.minecraft.font, name, KeyBindsList.this.width / 2 - width / 2,
                    getContentBottom() - 9 - 1, -1);
        }

        public List<? extends GuiEventListener> children() {
            return List.of();
        }

        protected void refreshEntry() {}
    }

    /** A key mapping: its name, the button that sets its key (yellow where it collides with another's), its reset. */
    public class KeyEntry extends Entry {
        private static final Component RESET_BUTTON_TITLE = Component.translatable("controls.reset");
        private final KeyMapping key;
        private final Component name;
        private final Button changeButton;
        private final Button resetButton;
        private boolean hasCollision;

        KeyEntry(KeyMapping key, Component name) {
            this.key = key;
            this.name = name;
            this.changeButton = Button.builder(name, button -> {
                KeyBindsList.this.keyBindsScreen.selectedKey = key;
                KeyBindsList.this.resetMappingAndUpdateButtons();
            }).bounds(0, 0, 75, 20).build();
            this.resetButton = Button.builder(RESET_BUTTON_TITLE, button -> {
                key.setKey(key.getDefaultKey());
                KeyBindsList.this.resetMappingAndUpdateButtons();
            }).bounds(0, 0, 50, 20).build();
            refreshEntry();
        }

        public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered,
                float partialTick) {
            int resetX = KeyBindsList.this.scrollBarX() - resetButton.getWidth() - 10;
            int y = getContentY() - 2;
            resetButton.setPosition(resetX, y);
            resetButton.extractRenderState(graphics, mouseX, mouseY, partialTick);
            int changeX = resetX - 5 - changeButton.getWidth();
            changeButton.setPosition(changeX, y);
            changeButton.extractRenderState(graphics, mouseX, mouseY, partialTick);
            graphics.text(KeyBindsList.this.minecraft.font, name, getContentX(), getContentYMiddle() - 9 / 2, -1);
            if (hasCollision) {
                int left = changeButton.getX() - 6;
                graphics.fill(left, getContentY() - 1, left + 3, getContentBottom(), 0xFFFFFF00);
            }
        }

        public List<? extends GuiEventListener> children() {
            return List.of(changeButton, resetButton);
        }

        protected void refreshEntry() {
            changeButton.setMessage(key.getTranslatedKeyMessage());
            resetButton.active = !key.isDefault();
            hasCollision = false;
            MutableComponent others = Component.empty();
            if (!key.isUnbound()) {
                for (KeyMapping other : KeyBindsList.this.minecraft.options.keyMappings) {
                    if (other != key && key.same(other)) {
                        if (hasCollision) {
                            others.append(", ");
                        }
                        hasCollision = true;
                        others.append(Component.translatable(other.getName()));
                    }
                }
            }
            if (hasCollision) {
                changeButton.setMessage(Component.literal("[ ")
                        .append(changeButton.getMessage().copy().withStyle(ChatFormatting.WHITE))
                        .append(" ]").withStyle(ChatFormatting.YELLOW));
                changeButton.setTooltip(Tooltip.create(Component.translatable("controls.keybinds.duplicateKeybinds",
                        others)));
            } else {
                changeButton.setTooltip(null);
            }
            if (KeyBindsList.this.keyBindsScreen.selectedKey == key) {
                changeButton.setMessage(Component.literal("> ")
                        .append(changeButton.getMessage().copy().withStyle(ChatFormatting.WHITE,
                                ChatFormatting.UNDERLINE))
                        .append(" <").withStyle(ChatFormatting.YELLOW));
            }
        }

        protected KeyEntry() {
            this(null, Component.empty());
        }
    }

    public abstract static class Entry extends ContainerObjectSelectionList.Entry<Entry> {
        public Entry() {}

        /** The entry's buttons as its key mapping is now (vanilla's {@code refreshEntry}). */
        abstract void refreshEntry();
    }
}
