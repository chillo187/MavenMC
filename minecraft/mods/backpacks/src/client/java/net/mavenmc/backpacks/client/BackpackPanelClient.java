package net.mavenmc.backpacks.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.mavenmc.backpacks.BackSlot;
import net.mavenmc.backpacks.BackpackItem;
import net.mavenmc.backpacks.BackpackPanel;
import net.mavenmc.backpacks.SlotIndices;
import net.mavenmc.backpacks.WornBackpackSlot;
import net.mavenmc.backpacks.client.mixin.AbstractContainerScreenAccessor;
import net.mavenmc.backpacks.client.mixin.AbstractRecipeBookScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * The side panel left of the survival inventory (owner decisions 2026-12-05): shows the worn backpack's slots, can be
 * folded in and out with a small button, and shares its place with the recipe book – opening one closes the other.
 */
public final class BackpackPanelClient {
    /** Whether the backpack panel is shown (for True Accessories, which shares the place left of the inventory). */
    public static boolean isOpen() {
        return BackpackPanel.visible;
    }

    /** Folds the backpack panel in (for True Accessories when its sidebar opens). */
    public static void close() {
        wanted = false;
        BackpackPanel.visible = false;
    }

    /** The player's choice (button); the panel is shown when this is true, a backpack is worn and no recipe book is open. */
    private static boolean wanted = true;
    private static Button button;

    private BackpackPanelClient() {
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen inventory)) {
                return;
            }
            Button toggle = Button.builder(Component.literal("<"), b -> toggle(inventory))
                    .bounds(0, 0, 12, 12)
                    .tooltip(Tooltip.create(Component.translatable("gui.true_backpacks.panel.toggle")))
                    .build();
            button = toggle;
            Screens.getWidgets(screen).add(toggle);
            ScreenEvents.beforeExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> update(inventory));
            ScreenEvents.afterBackground(screen).register((s, graphics, mouseX, mouseY, delta) -> draw(inventory, graphics));
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!(client.gui.screen() instanceof InventoryScreen)) {
                BackpackPanel.visible = false;
            }
        });
    }

    private static int wornSlots() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return 0;
        }
        ItemStack worn = BackSlot.worn(minecraft.player);
        return worn.getItem() instanceof BackpackItem item ? item.tier().slots() : 0;
    }

    private static boolean recipeBookOpen(InventoryScreen screen) {
        return ((AbstractRecipeBookScreenAccessor) screen).trueBackpacks$recipeBook().isVisible();
    }

    private static void toggle(InventoryScreen screen) {
        wanted = !wanted;
        if (wanted && recipeBookOpen(screen)) {
            ((AbstractRecipeBookScreenAccessor) screen).trueBackpacks$toggleRecipeBook();
        }
        if (wanted && !AccessorySidebarBridge.close()) {
            wanted = false;
        }
        update(screen);
    }

    private static void update(InventoryScreen screen) {
        SlotIndices.fix(screen.getMenu());
        boolean worn = wornSlots() > 0;
        if (recipeBookOpen(screen)) {
            wanted = false;
        }
        // Same place as the True Accessories sidebar: opening it folds the backpack panel in.
        if (AccessorySidebarBridge.isOpen()) {
            wanted = false;
        }
        BackpackPanel.visible = worn && wanted;
        if (button != null) {
            AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
            // Just above the corner between panel and inventory: visible in both states, never over a slot.
            button.setX(pos.trueBackpacks$leftPos() - 13);
            button.setY(pos.trueBackpacks$topPos() - 13);
            button.visible = worn;
            button.setMessage(Component.literal(BackpackPanel.visible ? ">" : "<"));
        }
    }

    private static void draw(InventoryScreen screen, GuiGraphicsExtractor graphics) {
        int slots = wornSlots();
        if (!BackpackPanel.visible || slots == 0) {
            return;
        }
        AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
        int x = pos.trueBackpacks$leftPos() + WornBackpackSlot.PANEL_X;
        int y = pos.trueBackpacks$topPos();
        int w = WornBackpackSlot.PANEL_WIDTH;
        int h = 14 + WornBackpackSlot.rows(slots) * 18;
        // Vanilla-style window: dark rim, light bevel, grey body.
        graphics.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        graphics.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFFFFFFF);
        graphics.fill(x + 3, y + 3, x + w - 1, y + h - 1, 0xFF555555);
        graphics.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xFFC6C6C6);
        for (int i = 0; i < slots; i++) {
            int sx = x + 7 + (i % WornBackpackSlot.COLUMNS) * 18;
            int sy = y + 7 + (i / WornBackpackSlot.COLUMNS) * 18;
            graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF373737);
            graphics.fill(sx + 1, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
            graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFF8B8B8B);
        }
    }

    /** Whether a screen point lies on the shown panel (used so clicks there don't drop the carried item). */
    public static boolean isOverPanel(Object screen, double mouseX, double mouseY) {
        if (!(screen instanceof InventoryScreen) || !BackpackPanel.visible) {
            return false;
        }
        int slots = wornSlots();
        if (slots == 0) {
            return false;
        }
        AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
        int x = pos.trueBackpacks$leftPos() + WornBackpackSlot.PANEL_X;
        int y = pos.trueBackpacks$topPos();
        return mouseX >= x && mouseX < x + WornBackpackSlot.PANEL_WIDTH && mouseY >= y && mouseY < y + 14 + WornBackpackSlot.rows(slots) * 18;
    }
}
