// Kiln's stand-in (D-352): the advancements screen as vanilla's is shaped, for a mod's screen that extends it
// (Paginated Advancements'). Horizon draws the game's own advancements screen; this one draws nothing of its own.

package net.minecraft.client.gui.screens.advancements;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientAdvancements;
import net.minecraft.network.chat.Component;

public class AdvancementsScreen extends Screen implements ClientAdvancements.Listener {
    private final ClientAdvancements advancements;
    private final Screen lastScreen;

    public AdvancementsScreen(ClientAdvancements advancements) {
        this(advancements, null);
    }

    public AdvancementsScreen(ClientAdvancements advancements, Screen lastScreen) {
        super(Component.translatable("gui.advancements"));
        this.advancements = advancements;
        this.lastScreen = lastScreen;
    }

    protected AdvancementsScreen() {
        this(null, null);
    }

    /** As vanilla's: the screen's own clicks (the tabs are a mod's here), else the widgets'. */
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return super.mouseClicked(event, doubleClick);
    }

    /** As vanilla's: the advancements key closes it, as Escape does. */
    @Override
    public boolean keyPressed(KeyEvent event) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.options != null && mc.options.keyAdvancements != null && mc.options.keyAdvancements.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onAdvancementsUpdated() {}

    @Override
    public void onSelectedTabChanged(AdvancementHolder holder) {}

    @Override
    public void onAdvancementsCleared() {}
}
