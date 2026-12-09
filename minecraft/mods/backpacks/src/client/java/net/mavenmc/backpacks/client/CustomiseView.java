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
 * "Customise backpack" (R4, restyled in R5): replaces the backpack panel while open (the player inventory stays).
 * Left a large preview of the hovered or current design, right the five designs as parchment buttons; locked ones show
 * a progress bar, the condition and numbers are in the tooltip. Placed backpacks keep their design.
 */
public final class CustomiseView {
    static final int BACK_X = 8;
    static final int BACK_Y = 7;
    static final int PREVIEW_X = 8;
    static final int PREVIEW_Y = 19;
    static final int PREVIEW_W = 52;
    static final int PREVIEW_H = 98;
    static final int ROW_X = 66;
    static final int ROW_Y = 19;
    static final int ROW_W = 102;
    static final int ROW_H = 18;
    static final int ROW_STEP = 20;

    private CustomiseView() {
    }

    /** Screen x/y of a design row (for tests). */
    public static int rowX(BackpackScreen screen) {
        return screen.left() + ROW_X;
    }

    public static int rowY(BackpackScreen screen, BackpackDesign design) {
        return screen.top() + ROW_Y + design.ordinal() * ROW_STEP;
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static BackpackDesign rowAt(BackpackScreen screen, double mx, double my) {
        for (BackpackDesign design : BackpackDesign.values()) {
            if (inside(mx, my, rowX(screen), rowY(screen, design), ROW_W, ROW_H)) {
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
        Component name = Component.translatable("design.true_backpacks." + shown.id());
        int nameY = y + PREVIEW_Y + 66;
        for (var line : font.split(name, PREVIEW_W - 6)) {
            graphics.text(font, line, x + PREVIEW_X + (PREVIEW_W - font.width(line)) / 2, nameY, BackpackStyle.INK, false);
            nameY += 10;
        }

        for (BackpackDesign design : BackpackDesign.values()) {
            extractRow(screen, graphics, font, menu, design, design == hovered);
        }

        if (back) {
            graphics.setTooltipForNextFrame(font, List.of(Component.translatable("gui.true_backpacks.back")),
                    Optional.empty(), mouseX, mouseY);
        } else if (hovered != null) {
            graphics.setTooltipForNextFrame(font, tooltip(menu, hovered), Optional.empty(), mouseX, mouseY);
        }
    }

    private static void extractRow(BackpackScreen screen, GuiGraphicsExtractor graphics, Font font, BackpackMenu menu,
                                   BackpackDesign design, boolean hovered) {
        int x = rowX(screen);
        int y = rowY(screen, design);
        boolean unlocked = menu.progress(design) >= design.target();
        boolean current = design == menu.design();
        BackpackStyle.button(graphics, x, y, ROW_W, ROW_H, hovered && unlocked && menu.customisable(), current);
        graphics.item(new ItemStack(BackpackItems.get(design)), x + 1, y + 1);
        Component name = Component.translatable("design.true_backpacks." + design.id());
        if (unlocked) {
            graphics.text(font, name, x + 20, y + 5, BackpackStyle.INK, false);
        } else {
            graphics.fill(x + 1, y + 1, x + 17, y + 17, 0x60E9DDC4);
            graphics.text(font, name, x + 20, y + 2, BackpackStyle.INK_SOFT, false);
            int barX = x + 20;
            int barY = y + 12;
            int barW = ROW_W - 20 - 5;
            graphics.fill(barX, barY, barX + barW, barY + 3, BackpackStyle.SLOT_DARK);
            int filled = barW * menu.progress(design) / design.target();
            graphics.fill(barX, barY, barX + filled, barY + 3, BackpackStyle.PROGRESS);
        }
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
