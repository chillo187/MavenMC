package net.mavenmc.backpacks.client;

import java.util.List;
import net.mavenmc.backpacks.ModuleTooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * The contents of a quiver or tool belt drawn like vanilla's bundle tooltip (owner request 2026-12-10), with the bundle's own sprites:
 * the arrow stacks in a grid of four per row, or a short description when empty, then the fill bar with "Empty" or
 * "Full".
 */
final class ClientModuleTooltip implements ClientTooltipComponent {
    private static final Identifier SLOT = Identifier.withDefaultNamespace("container/bundle/slot_background");
    private static final Identifier BAR_BORDER = Identifier.withDefaultNamespace("container/bundle/bundle_progressbar_border");
    private static final Identifier BAR_FILL = Identifier.withDefaultNamespace("container/bundle/bundle_progressbar_fill");
    private static final Identifier BAR_FULL = Identifier.withDefaultNamespace("container/bundle/bundle_progressbar_full");
    private static final Component EMPTY = Component.translatable("item.minecraft.bundle.empty");
    private static final Component FULL = Component.translatable("item.minecraft.bundle.full");
    private static final int WIDTH = 96;
    private static final int SLOT_SIZE = 24;
    private static final int COLUMNS = 4;
    private static final int BAR_HEIGHT = 13;
    private static final int MARGIN = 4;

    private final List<ItemStack> stacks;
    private final int count;
    private final int capacity;
    private final Component description;

    ClientModuleTooltip(ModuleTooltip tooltip) {
        this.stacks = tooltip.contents().nonEmptyItemCopyStream().toList();
        this.count = tooltip.count();
        this.capacity = tooltip.capacity();
        this.description = Component.translatable(tooltip.emptyDescription());
    }

    private int rows() {
        return (stacks.size() + COLUMNS - 1) / COLUMNS;
    }

    private int contentHeight(Font font) {
        return stacks.isEmpty() ? font.split(description, WIDTH).size() * font.lineHeight : rows() * SLOT_SIZE;
    }

    @Override
    public int getHeight(Font font) {
        return contentHeight(font) + MARGIN + BAR_HEIGHT + MARGIN;
    }

    @Override
    public int getWidth(Font font) {
        return WIDTH;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        if (stacks.isEmpty()) {
            graphics.textWithWordWrap(font, description, x, y, WIDTH, 0xFFAAAAAA);
        } else {
            for (int i = 0; i < stacks.size(); i++) {
                int sx = x + (i % COLUMNS) * SLOT_SIZE;
                int sy = y + (i / COLUMNS) * SLOT_SIZE;
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, sx, sy, SLOT_SIZE, SLOT_SIZE);
                graphics.item(stacks.get(i), sx + 4, sy + 4);
                graphics.itemDecorations(font, stacks.get(i), sx + 4, sy + 4);
            }
        }
        int barY = y + contentHeight(font) + MARGIN;
        boolean full = count >= capacity;
        int fill = Math.clamp((long) count * (WIDTH - 2) / Math.max(1, capacity), count > 0 ? 1 : 0, WIDTH - 2);
        if (fill > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, full ? BAR_FULL : BAR_FILL, x + 1, barY, fill, BAR_HEIGHT);
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BAR_BORDER, x, barY, WIDTH, BAR_HEIGHT);
        Component text = count == 0 ? EMPTY : full ? FULL : null;
        if (text != null) {
            graphics.centeredText(font, text, x + WIDTH / 2, barY + 3, 0xFFFFFFFF);
        }
    }
}
