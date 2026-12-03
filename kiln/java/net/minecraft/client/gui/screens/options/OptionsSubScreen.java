package net.minecraft.client.gui.screens.options;

import net.minecraft.client.Options;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.OptionsList;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Vanilla's options page: a title in the header, the page's contents, a Done button in the footer, laid out by its
 * {@link HeaderAndFooterLayout}. The game's own pages are Horizon's; Kiln's is for the pages a mod opens or puts in
 * place of the game's (horizon-gaps {@code takeover}, D-335: Controlling's Key Binds). Its options list is the game's
 * stand-in: a page of a mod's own gives its own contents.
 */
public abstract class OptionsSubScreen extends Screen {
    protected final Screen lastScreen;
    protected final Options options;
    public OptionsList list;
    public final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);

    public OptionsSubScreen(Screen lastScreen, Options options, Component title) {
        super(title);
        this.lastScreen = lastScreen;
        this.options = options;
    }

    protected void init() {
        addTitle();
        addContents();
        addFooter();
        layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
    }

    protected void addTitle() {
        layout.addTitleHeader(title, font);
    }

    /** The page's contents; vanilla's pages add an options list here, a page of Kiln's has none of the game's. */
    protected void addContents() {
        addOptions();
    }

    /** The options of vanilla's list; a page of a mod's own has its own contents. */
    protected void addOptions() {}

    protected void addFooter() {
        layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).width(200).build());
    }

    protected void repositionElements() {
        layout.arrangeElements();
        if (list != null) {
            list.updateSize(width, layout);
        }
    }

    public void removed() {
        // The game saves its options itself (Horizon's), as a key a page changed goes to it.
    }

    public void onClose() {
        minecraft.gui.setScreen(lastScreen);
    }

    protected OptionsSubScreen() {
        this(null, null, Component.empty());
    }
}
