package net.mavenmc.accessories.client;

import net.mavenmc.accessories.client.mixin.AbstractContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/**
 * The fold-out accessory sidebar (owner request 2026-12-07): a small button on the player preview of the survival
 * inventory opens and closes Trinkets' slot sidebar. Folded in by default; the state lasts for the game session.
 */
public final class AccessorySidebar {
    /** Button position relative to the inventory: top-left corner of the player preview. */
    static final int BUTTON_X = 27;
    static final int BUTTON_Y = 9;
    static final int BUTTON_SIZE = 10;
    private static boolean open;

    private AccessorySidebar() {
    }

    public static boolean isOpen() {
        return open;
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen inventory)) {
                return;
            }
            Button button = Button.builder(label(), b -> {
                open = !open;
                b.setMessage(label());
            }).bounds(0, 0, BUTTON_SIZE, BUTTON_SIZE)
                    .tooltip(Tooltip.create(Component.translatable("gui.true_accessories.sidebar.toggle")))
                    .build();
            Screens.getWidgets(screen).add(button);
            // Follows the inventory when the recipe book moves it.
            ScreenEvents.beforeExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) inventory;
                button.setX(pos.trueAccessories$leftPos() + BUTTON_X);
                button.setY(pos.trueAccessories$topPos() + BUTTON_Y);
            });
        });
    }

    private static Component label() {
        return Component.literal(open ? "-" : "+");
    }
}
