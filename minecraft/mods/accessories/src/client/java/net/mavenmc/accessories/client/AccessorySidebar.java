package net.mavenmc.accessories.client;

import eu.pb4.trinkets.impl.TrinketsConfig;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.mavenmc.accessories.TrueAccessories;
import net.mavenmc.accessories.client.mixin.AbstractContainerScreenAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;

/**
 * The fold-out accessory panel, laid out like the Accessories mod by Wisp Forest (owner request 2026-12-07): a separate
 * panel left of the inventory with one column of slots and a visibility button on every slot's top-right corner
 * (sprites copied from Accessories, MIT). It opens with a ring button right of the recipe book, in the recipe book
 * button's style (owner request 2026-12-09, replaces the figure icon on the player preview).
 */
public final class AccessorySidebar {
    /** Distance between the inventory and the panel's slot column (pixels, added to Trinkets' layout). */
    public static final int GAP = 12;
    /** Visibility button exactly like Accessories (ComponentUtils.createSlotWithToggle): 5x5 at (14, -1) of the 18x18 cell. */
    public static final int TOGGLE_X = 13;
    public static final int TOGGLE_Y = -2;
    public static final int TOGGLE_SIZE = 5;
    /** Panel border around the slot column (the panel sprite has a 5 px nine-slice border). */
    static final int PADDING = 7;
    /**
     * Ring button: 20x18 like the recipe book button (vanilla: leftPos + 104, height / 2 - 22), 2 px right of it.
     */
    public static final int BUTTON_X = 104 + 20 + 2;
    public static final int BUTTON_WIDTH = 20;
    public static final int BUTTON_HEIGHT = 18;

    private static final Identifier PANEL = sprite("panel");
    private static final Identifier SLOT = sprite("slot");
    private static final Identifier SHOWN = sprite("visibility_shown");
    private static final Identifier HIDDEN = sprite("visibility_hidden");
    private static final Identifier HIGHLIGHTED = sprite("visibility_highlighted");
    private static final WidgetSprites OPEN = new WidgetSprites(sprite("ring_button"), sprite("ring_button_highlighted"));
    private static boolean open;

    private AccessorySidebar() {
    }

    private static Identifier sprite(String name) {
        return TrueAccessories.id("sidebar/" + name);
    }

    public static boolean isOpen() {
        return open;
    }

    /**
     * Folds the sidebar in. Public API for True Backpacks, which calls it by name when its side panel opens at the same
     * place left of the inventory (request 2026-12-07).
     */
    public static void close() {
        open = false;
    }

    public static boolean visibilityTogglesEnabled() {
        TrinketsConfig.Gameplay gameplay = TrinketsConfig.serverSyncedGameplay;
        return gameplay != null && gameplay.equipmentHiding;
    }

    public static Identifier visibilitySprite(boolean visible, boolean hovered) {
        return hovered ? HIGHLIGHTED : visible ? SHOWN : HIDDEN;
    }

    public static boolean isAtVisibilityToggle(int left, int top, Slot slot, double mouseX, double mouseY) {
        int x = left + slot.x + TOGGLE_X;
        int y = top + slot.y + TOGGLE_Y;
        return mouseX >= x && mouseX < x + TOGGLE_SIZE && mouseY >= y && mouseY < y + TOGGLE_SIZE;
    }

    /** Panel rectangle in screen coordinates (x, y, width, height), or {@code null} without accessory slots. */
    static int[] panel(AbstractContainerScreen<?> screen) {
        AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (Slot slot : screen.getMenu().slots) {
            if (isAccessorySlot(slot)) {
                minX = Math.min(minX, slot.x);
                minY = Math.min(minY, slot.y);
                maxX = Math.max(maxX, slot.x + 16);
                maxY = Math.max(maxY, slot.y + 16);
            }
        }
        if (minX == Integer.MAX_VALUE) {
            return null;
        }
        return new int[] {pos.trueAccessories$leftPos() + minX - PADDING, pos.trueAccessories$topPos() + minY - PADDING,
                maxX - minX + 2 * PADDING, maxY - minY + 2 * PADDING};
    }

    public static boolean isInsidePanel(AbstractContainerScreen<?> screen, double x, double y) {
        int[] panel = open ? panel(screen) : null;
        return panel != null && x >= panel[0] && x < panel[0] + panel[2] && y >= panel[1] && y < panel[1] + panel[3];
    }

    private static boolean isAccessorySlot(Slot slot) {
        return slot.getClass().getName().equals("eu.pb4.trinkets.impl.slots.SurvivalTrinketSlot");
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen inventory)) {
                return;
            }
            ImageButton button = new ImageButton(0, 0, BUTTON_WIDTH, BUTTON_HEIGHT, OPEN, b -> open = !open) {
                // Lit while the sidebar is open (or hovered), grey only when folded in (owner feedback 2026-12-07).
                // Replaces the screen focus, which kept the button lit after closing the sidebar with a click.
                @Override
                public boolean isFocused() {
                    return open;
                }
            };
            Tooltip tooltip = Tooltip.create(Component.translatable("gui.true_accessories.sidebar.toggle"));
            Screens.getWidgets(screen).add(button);
            // Follows the inventory when the recipe book moves it; same height as the recipe book button.
            ScreenEvents.beforeExtract(screen).register((s, graphics, mouseX, mouseY, delta) -> {
                AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) inventory;
                button.setX(pos.trueAccessories$leftPos() + BUTTON_X);
                button.setY(inventory.height / 2 - 22);
                // Tooltip only under the mouse: a widget also shows its tooltip while focused, and isFocused() above
                // is true whenever the sidebar is open – the tooltip stuck after reopening the inventory (owner
                // report 2026-12-09).
                boolean hovered = mouseX >= button.getX() && mouseX < button.getX() + BUTTON_WIDTH
                        && mouseY >= button.getY() && mouseY < button.getY() + BUTTON_HEIGHT;
                button.setTooltip(hovered ? tooltip : null);
            });
            ScreenEvents.afterBackground(screen).register((s, graphics, mouseX, mouseY, delta) -> draw(inventory, graphics));
        });
    }

    private static void draw(InventoryScreen screen, GuiGraphicsExtractor graphics) {
        int[] panel = open ? panel(screen) : null;
        if (panel == null) {
            return;
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PANEL, panel[0], panel[1], panel[2], panel[3]);
        AbstractContainerScreenAccessor pos = (AbstractContainerScreenAccessor) screen;
        for (Slot slot : screen.getMenu().slots) {
            if (isAccessorySlot(slot)) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, pos.trueAccessories$leftPos() + slot.x - 1,
                        pos.trueAccessories$topPos() + slot.y - 1, 18, 18);
            }
        }
    }
}
