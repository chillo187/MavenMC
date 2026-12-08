package net.mavenmc.backpacks.client;

import net.mavenmc.backpacks.BackpackSlots;
import net.mavenmc.backpacks.BackpackTooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

/**
 * The backpack contents as a grid of inventory slots in the item tooltip, like the Shulker Box Tooltip mod
 * (owner request 2026-12-07): 9 slots per row, rows up to the last unlocked slot (still locked ones darker), items
 * with their counts.
 */
final class ClientBackpackTooltip implements ClientTooltipComponent {
    static final int COLUMNS = 9;
    static final int SLOT = 18;
    private final NonNullList<ItemStack> items;
    private final int rows;
    private final int unlocked;

    ClientBackpackTooltip(BackpackTooltip tooltip) {
        items = NonNullList.withSize(BackpackSlots.MAX, ItemStack.EMPTY);
        tooltip.contents().copyInto(items);
        unlocked = tooltip.slots();
        rows = (unlocked + COLUMNS - 1) / COLUMNS;
    }

    @Override
    public int getHeight(Font font) {
        return rows * SLOT + 2;
    }

    @Override
    public int getWidth(Font font) {
        return COLUMNS * SLOT;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        for (int i = 0; i < rows * COLUMNS; i++) {
            int sx = x + (i % COLUMNS) * SLOT;
            int sy = y + (i / COLUMNS) * SLOT;
            // Vanilla inventory slot: dark top-left edge, white bottom-right edge, grey inside.
            graphics.fill(sx, sy, sx + SLOT, sy + SLOT, 0xFF373737);
            graphics.fill(sx + 1, sy + 1, sx + SLOT, sy + SLOT, 0xFFFFFFFF);
            graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, i < unlocked ? 0xFF8B8B8B : 0xFF5A5A5A);
            ItemStack stack = items.get(i);
            if (!stack.isEmpty()) {
                graphics.item(stack, sx + 1, sy + 1);
                graphics.itemDecorations(font, stack, sx + 1, sy + 1);
            }
        }
    }
}
