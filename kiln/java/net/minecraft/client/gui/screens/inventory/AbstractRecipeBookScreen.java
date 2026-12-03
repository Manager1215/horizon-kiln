package net.minecraft.client.gui.screens.inventory;

import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.RecipeBookMenu;

/** Kiln's stand-in for {@code AbstractRecipeBookScreen}: a container screen with the recipe book (never open, D-156). */
public abstract class AbstractRecipeBookScreen<T extends RecipeBookMenu> extends AbstractContainerScreen<T> {
    // Public, as JEI's access widener makes it.
    public final RecipeBookComponent<?> recipeBookComponent;

    public AbstractRecipeBookScreen(T menu, RecipeBookComponent<?> recipeBookComponent, Inventory inventory,
            Component title) {
        super(menu, inventory, title);
        this.recipeBookComponent = recipeBookComponent;
    }

    /** Kiln's own: a screen whose book is Kiln's, never open. */
    protected AbstractRecipeBookScreen(T menu, Inventory inventory, Component title) {
        this(menu, RecipeBookComponent.kiln$closed(menu), inventory, title);
    }
    /** The mirror of the game's recipe book button, and whether the mods left it shown when it was added. */
    private net.minecraft.client.gui.components.ImageButton kiln$button;
    private boolean kiln$buttonShown;

    /**
     * The window placed, then vanilla's recipe book button ({@code initButton}), as a mirror of the game's: the game
     * draws and runs its own. The mirror enters as vanilla's does, shown and active, so the mods' mixins and events
     * meet it as they would vanilla's: one that hides it there (Not Enough Recipe Book sets it invisible at
     * {@code addRenderableWidget}'s head) or takes it away hides the game's too. Kiln keeps what they left, then hides
     * its own mirror, which is never drawn nor clicked ({@code kiln.GameWidgets}, horizon-gaps' {@code screens}, D-306).
     */
    @Override
    protected void init() {
        super.init();
        int x = this instanceof InventoryScreen ? leftPos + 104 : this instanceof AbstractFurnaceScreen<?> ? leftPos + 20
                : leftPos + 5;
        int y = height / 2 - (this instanceof InventoryScreen ? 22 : 49);
        net.minecraft.client.gui.components.ImageButton button = new net.minecraft.client.gui.components.ImageButton(x,
                y, 20, 18, RecipeBookComponent.RECIPE_BUTTON_SPRITES, b -> {});
        button.visible = true;
        button.active = true;
        addRenderableWidget(button);
        kiln$button = button;
        kiln$buttonShown = button.visible;
        button.visible = false;
        button.active = false;
    }

    /** Kiln's own (D-306): whether the mods left vanilla's recipe book button on this screen, shown. */
    public boolean kiln$recipeButtonShown() {
        return kiln$button != null && kiln$buttonShown && children().contains(kiln$button);
    }

    /** Vanilla's: the container's click (the recipe book's ghost recipe is the game's, D-306). */
    @Override
    public void slotClicked(net.minecraft.world.inventory.Slot slot, int slotId, int button,
            net.minecraft.world.inventory.ContainerInput input) {
        super.slotClicked(slot, slotId, button, input);
    }
}
