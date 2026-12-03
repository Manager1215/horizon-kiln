package net.minecraft.client.gui.components.toasts;

import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Kiln's stand-in for {@code AdvancementToast}: an advancement just made, which the game shows as its own toast.
 * {@link net.minecraft.client.multiplayer.ClientAdvancements} gives one to the client's toasts as vanilla's does, so a
 * mod that takes the toasts over (Advancement Plaques' wrapper, D-337) gets it; Kiln draws none itself.
 */
public class AdvancementToast implements Toast {
    public static final int DISPLAY_TIME = 5000;

    public AdvancementHolder advancement;
    private Toast.Visibility wantedVisibility = Toast.Visibility.HIDE;

    public AdvancementToast(AdvancementHolder advancement) {
        this.advancement = advancement;
    }

    protected AdvancementToast() {}

    @Override
    public Toast.Visibility getWantedVisibility() {
        return wantedVisibility;
    }

    /** As vanilla's: shown for five seconds, times the game's notification time. */
    @Override
    public void update(ToastManager manager, long fullyVisibleForMs) {
        wantedVisibility = fullyVisibleForMs >= DISPLAY_TIME * manager.getNotificationDisplayTimeMultiplier()
                ? Toast.Visibility.HIDE : Toast.Visibility.SHOW;
    }

    /** The game draws its own. */
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long fullyVisibleForMs) {}
}
