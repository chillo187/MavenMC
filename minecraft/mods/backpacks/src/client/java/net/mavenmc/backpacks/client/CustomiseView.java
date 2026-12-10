package net.mavenmc.backpacks.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.mavenmc.backpacks.BackpackDesign;
import net.mavenmc.backpacks.BackpackItems;
import net.mavenmc.backpacks.BackpackMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * "Customise backpack" (R4, restyled in R5, grid since the Backpacked designs 2026-12-09): replaces the backpack panel
 * while open (the player inventory stays). Left a large preview of the hovered or current design, right all designs
 * as a 5 x 3 grid of icons (locked ones greyed with a padlock), below the grid the name and, for locked designs, a
 * progress bar; the condition and numbers are in the tooltip. Placed backpacks keep their design.
 */
public final class CustomiseView {
    static final net.minecraft.resources.Identifier CHECK = net.mavenmc.backpacks.TrueBackpacks.id("container/check");
    static final int BACK_X = 8;
    static final int BACK_Y = 7;
    static final int PREVIEW_X = 8;
    static final int PREVIEW_Y = 19;
    static final int PREVIEW_W = 52;
    static final int PREVIEW_H = 98;
    static final int GRID_X = 66;
    static final int GRID_Y = 19;
    static final int COLUMNS = 5;
    static final int CELL = 20;
    static final int CELL_STEP = 21;
    static final int INFO_Y = GRID_Y + 3 * CELL_STEP + 4;
    static final int INFO_W = COLUMNS * CELL_STEP - 1;

    private CustomiseView() {
    }

    /** Screen x/y of a design's grid cell (for tests). */
    public static int cellX(BackpackScreen screen, BackpackDesign design) {
        return screen.left() + GRID_X + design.ordinal() % COLUMNS * CELL_STEP;
    }

    public static int cellY(BackpackScreen screen, BackpackDesign design) {
        return screen.top() + GRID_Y + design.ordinal() / COLUMNS * CELL_STEP;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static BackpackDesign rowAt(BackpackScreen screen, double mx, double my) {
        for (BackpackDesign design : BackpackDesign.values()) {
            if (inside(mx, my, cellX(screen, design), cellY(screen, design), CELL, CELL)) {
                return design;
            }
        }
        return null;
    }

    private static boolean overBack(BackpackScreen screen, double mx, double my) {
        return inside(mx, my, screen.left() + BACK_X - 2, screen.top() + BACK_Y - 2, 13, 11);
    }

    static void extract(BackpackScreen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        BackpackMenu menu = screen.getMenu();
        Font font = screen.textFont();
        int x = screen.left();
        int y = screen.top();
        BackpackStyle.panel(graphics, x, y, BackpackScreen.WIDTH, BackpackScreen.BACKPACK_H, false);

        boolean back = overBack(screen, mouseX, mouseY);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BackpackScreen.BACK, x + BACK_X, y + BACK_Y, 9, 9, back ? 1.0F : 0.65F);
        Component title = Component.translatable("gui.true_backpacks.customise");
        graphics.text(font, title, x + (BackpackScreen.WIDTH - font.width(title)) / 2, y + 7, BackpackStyle.INK, false);

        BackpackDesign hovered = rowAt(screen, mouseX, mouseY);
        BackpackDesign shown = hovered != null ? hovered : menu.design();
        BackpackStyle.slot(graphics, x + PREVIEW_X, y + PREVIEW_Y, PREVIEW_W, false);
        graphics.fill(x + PREVIEW_X + 1, y + PREVIEW_Y + PREVIEW_W - 1, x + PREVIEW_X + PREVIEW_W - 1,
                y + PREVIEW_Y + PREVIEW_H - 1, BackpackStyle.SLOT);
        graphics.fill(x + PREVIEW_X, y + PREVIEW_Y + PREVIEW_W, x + PREVIEW_X + 1, y + PREVIEW_Y + PREVIEW_H, BackpackStyle.SLOT_DARK);
        graphics.fill(x + PREVIEW_X + PREVIEW_W - 1, y + PREVIEW_Y + PREVIEW_W - 1, x + PREVIEW_X + PREVIEW_W,
                y + PREVIEW_Y + PREVIEW_H, BackpackStyle.SLOT_LIGHT);
        graphics.fill(x + PREVIEW_X, y + PREVIEW_Y + PREVIEW_H - 1, x + PREVIEW_X + PREVIEW_W, y + PREVIEW_Y + PREVIEW_H,
                BackpackStyle.SLOT_LIGHT);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x + PREVIEW_X + 2, y + PREVIEW_Y + 10);
        pose.scale(3.0F, 3.0F);
        graphics.item(new ItemStack(BackpackItems.get(shown)), 0, 0);
        pose.popMatrix();
        extractPreviewName(graphics, font, Component.translatable("design.true_backpacks." + shown.id()),
                x + PREVIEW_X + PREVIEW_W / 2, y + PREVIEW_Y + 66);

        for (BackpackDesign design : BackpackDesign.values()) {
            extractCell(screen, graphics, menu, design, design == hovered);
        }
        extractInfo(graphics, font, menu, shown, x + GRID_X, y + INFO_Y);

        if (back) {
            graphics.setTooltipForNextFrame(font, List.of(Component.translatable("gui.true_backpacks.back")),
                    Optional.empty(), mouseX, mouseY);
        } else if (hovered != null) {
            graphics.setTooltipForNextFrame(font, tooltip(menu, hovered), Optional.empty(), mouseX, mouseY);
        }
    }

    /**
     * Name under the preview, never broken inside a word (owner 2026-12-10): one line if it fits, else shrunk to fit
     * (down to 2/3 size); longer names are split at spaces and each line is shrunk the same way.
     */
    private static void extractPreviewName(GuiGraphicsExtractor graphics, Font font, Component name, int centreX, int y) {
        int room = PREVIEW_W - 6;
        float scale = Math.min(1.0F, room / (float) font.width(name));
        if (scale >= 2.0F / 3.0F) {
            drawScaled(graphics, font, name, centreX, y, scale);
            return;
        }
        String[] words = name.getString().split(" ");
        for (String word : words) {
            Component line = Component.literal(word);
            drawScaled(graphics, font, line, centreX, y, Math.min(1.0F, room / (float) font.width(line)));
            y += 10;
        }
    }

    private static void drawScaled(GuiGraphicsExtractor graphics, Font font, Component text, int centreX, int y, float scale) {
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(centreX - font.width(text) * scale / 2.0F, y + (1.0F - scale) * 4.0F);
        pose.scale(scale, scale);
        graphics.text(font, text, 0, 0, BackpackStyle.INK, false);
        pose.popMatrix();
    }

    private static void extractCell(BackpackScreen screen, GuiGraphicsExtractor graphics, BackpackMenu menu,
                                    BackpackDesign design, boolean hovered) {
        int x = cellX(screen, design);
        int y = cellY(screen, design);
        boolean unlocked = menu.progress(design) >= design.target();
        boolean current = design == menu.design();
        BackpackStyle.button(graphics, x, y, CELL, CELL, hovered && unlocked && menu.customisable(), current);
        graphics.item(new ItemStack(BackpackItems.get(design)), x + 2, y + 2);
        if (!unlocked) {
            graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, 0x6CC6C6C6);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BackpackScreen.LOCK, x + CELL - 10, y + CELL - 11, 9, 9);
        }
        if (current) {
            // The active design: a green tick in the corner where locked designs show the padlock (owner 2026-12-10).
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, CHECK, x + CELL - 10, y + CELL - 11, 9, 9);
        }
    }

    /** Name of the shown design under the grid; locked designs also get their progress as a bar with numbers. */
    private static void extractInfo(GuiGraphicsExtractor graphics, Font font, BackpackMenu menu, BackpackDesign design,
                                    int x, int y) {
        BackpackStyle.button(graphics, x, y, INFO_W, 28, false, false);
        Component name = Component.translatable("design.true_backpacks." + design.id());
        boolean unlocked = menu.progress(design) >= design.target();
        if (unlocked) {
            Component state = Component.translatable(design == menu.design() ? "gui.true_backpacks.design.current"
                    : "gui.true_backpacks.design.unlocked");
            graphics.text(font, name, x + (INFO_W - font.width(name)) / 2, y + 5, BackpackStyle.INK, false);
            graphics.text(font, state, x + (INFO_W - font.width(state)) / 2, y + 16, BackpackStyle.INK_SOFT, false);
            return;
        }
        graphics.text(font, name, x + (INFO_W - font.width(name)) / 2, y + 4, BackpackStyle.INK_SOFT, false);
        int barX = x + 5;
        int barW = INFO_W - 10;
        int barY = y + 16;
        graphics.fill(barX, barY, barX + barW, barY + 5, BackpackStyle.SLOT_DARK);
        graphics.fill(barX, barY, barX + barW * menu.progress(design) / design.target(), barY + 5, BackpackStyle.PROGRESS);
    }

    private static List<Component> tooltip(BackpackMenu menu, BackpackDesign design) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("design.true_backpacks." + design.id()).withStyle(ChatFormatting.YELLOW));
        boolean unlocked = menu.progress(design) >= design.target();
        if (unlocked) {
            lines.add(Component.translatable(design == menu.design() ? "gui.true_backpacks.design.current"
                    : menu.customisable() ? "gui.true_backpacks.design.choose" : "gui.true_backpacks.design.unlocked")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("design.true_backpacks." + design.id() + ".unlock").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("gui.true_backpacks.design.progress", menu.progress(design), design.target())
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        if (!menu.customisable()) {
            lines.add(Component.translatable("gui.true_backpacks.customise.placed").withStyle(ChatFormatting.RED));
        }
        return lines;
    }

    static void click(BackpackScreen screen, double mx, double my) {
        if (overBack(screen, mx, my)) {
            screen.closeCustomise();
            return;
        }
        BackpackDesign design = rowAt(screen, mx, my);
        BackpackMenu menu = screen.getMenu();
        if (design != null && menu.customisable() && design != menu.design() && menu.progress(design) >= design.target()) {
            screen.chooseDesign(design);
        }
    }
}
