package net.mavenmc.essentials.client.shulker;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;

/** The contents of a box as a grid of inventory slots in the box's color, the selected slot framed. */
final class ClientBoxTooltip implements ClientTooltipComponent {
    private static final int COLUMNS = 9;
    private static final int SLOT = 18;
    private final BoxTooltip data;

    ClientBoxTooltip(BoxTooltip data) {
        this.data = data;
    }

    @Override
    public int getHeight(Font font) {
        return (data.items().size() / COLUMNS) * SLOT + 2;
    }

    @Override
    public int getWidth(Font font) {
        return COLUMNS * SLOT;
    }

    /** Shown while an item is held too, so the contents can be seen before putting it in. */
    @Override
    public boolean showTooltipWithItemInHand() {
        return true;
    }

    /** 70 % of the slot grey, 30 % of the box color. */
    private static int mix(int grey, int tint) {
        int color = 0xFF000000;
        for (int shift = 0; shift < 24; shift += 8) {
            int a = (grey >> shift) & 0xFF;
            int b = (tint >> shift) & 0xFF;
            color |= ((a * 7 + b * 3) / 10) << shift;
        }
        return color;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        int inside = mix(0xFF8B8B8B, data.tint());
        int dark = mix(0xFF373737, data.tint());
        for (int i = 0; i < data.items().size(); i++) {
            int sx = x + (i % COLUMNS) * SLOT;
            int sy = y + (i / COLUMNS) * SLOT;
            // Vanilla inventory slot: dark top-left edge, light bottom-right edge, grey inside – tinted.
            graphics.fill(sx, sy, sx + SLOT, sy + SLOT, dark);
            graphics.fill(sx + 1, sy + 1, sx + SLOT, sy + SLOT, 0xFFFFFFFF);
            graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, inside);
            if (i == data.selected()) {
                // White frame and a lighter inside, like the selected slot of a bundle.
                graphics.fill(sx, sy, sx + SLOT, sy + SLOT, 0xFFFFFFFF);
                graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 0xFFC6C6C6);
            }
            ItemStack stack = data.items().get(i);
            if (!stack.isEmpty()) {
                graphics.item(stack, sx + 1, sy + 1);
                graphics.itemDecorations(font, stack, sx + 1, sy + 1);
            }
        }
    }
}
