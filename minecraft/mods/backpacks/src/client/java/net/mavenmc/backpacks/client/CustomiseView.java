package net.mavenmc.backpacks.client;

import java.util.ArrayList;
import java.util.List;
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
 * "Customise backpack" (rework R4): drawn over the backpack window while open. Left a large preview of the hovered or
 * current design, right the five designs; unlocked ones are chosen with a click, locked ones show a lock and a
 * progress bar (the condition and numbers in the tooltip). Placed backpacks keep their design.
 */
public final class CustomiseView {
    static final int PREVIEW_X = 8;
    static final int PREVIEW_Y = 20;
    static final int PREVIEW_W = 56;
    static final int PREVIEW_H = 72;
    static final int ROW_X = 70;
    static final int ROW_Y = 20;
    static final int ROW_W = 98;
    static final int ROW_H = 20;
    static final int ROW_STEP = 22;
    static final int BACK_X = 7;
    static final int BACK_Y = 6;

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

    static void extract(BackpackScreen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        BackpackMenu menu = screen.getMenu();
        Font font = screen.textFont();
        int x = screen.left();
        int y = screen.top();
        BackpackScreen.drawPanel(graphics, x, y, screen.width176(), screen.height222());

        boolean overBack = inside(mouseX, mouseY, x + BACK_X - 2, y + BACK_Y - 2, 13, 11);
        if (overBack) {
            graphics.fill(x + BACK_X - 2, y + BACK_Y - 2, x + BACK_X + 11, y + BACK_Y + 9, 0x40FFFFFF);
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BackpackScreen.backSprite(), x + BACK_X, y + BACK_Y, 9, 9);
        Component title = Component.translatable("gui.true_backpacks.customise");
        graphics.text(font, title, x + (screen.width176() - font.width(title)) / 2, y + 6, 0xFF404040, false);

        BackpackDesign hovered = rowAt(screen, mouseX, mouseY);
        BackpackDesign shown = hovered != null ? hovered : menu.design();
        BackpackScreen.drawSlot(graphics, x + PREVIEW_X, y + PREVIEW_Y, PREVIEW_W);
        graphics.fill(x + PREVIEW_X + 1, y + PREVIEW_Y + PREVIEW_W, x + PREVIEW_X + PREVIEW_W, y + PREVIEW_Y + PREVIEW_H, 0xFF8B8B8B);
        graphics.fill(x + PREVIEW_X, y + PREVIEW_Y + PREVIEW_W, x + PREVIEW_X + 1, y + PREVIEW_Y + PREVIEW_H, 0xFF373737);
        graphics.fill(x + PREVIEW_X + PREVIEW_W - 1, y + PREVIEW_Y + PREVIEW_W, x + PREVIEW_X + PREVIEW_W,
                y + PREVIEW_Y + PREVIEW_H, 0xFFFFFFFF);
        graphics.fill(x + PREVIEW_X, y + PREVIEW_Y + PREVIEW_H - 1, x + PREVIEW_X + PREVIEW_W, y + PREVIEW_Y + PREVIEW_H, 0xFFFFFFFF);
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(x + PREVIEW_X + 4, y + PREVIEW_Y + 6);
        pose.scale(3.0F, 3.0F);
        graphics.item(new ItemStack(BackpackItems.get(shown)), 0, 0);
        pose.popMatrix();
        Component name = Component.translatable("design.true_backpacks." + shown.id());
        graphics.text(font, name, x + PREVIEW_X + (PREVIEW_W - font.width(name)) / 2, y + PREVIEW_Y + PREVIEW_W + 4,
                0xFFFFFFFF, true);

        for (BackpackDesign design : BackpackDesign.values()) {
            extractRow(screen, graphics, font, menu, design, design == hovered);
        }

        if (!menu.customisable()) {
            Component note = Component.translatable("gui.true_backpacks.customise.placed");
            int lineY = y + ROW_Y + 5 * ROW_STEP + 6;
            for (var line : font.split(note, screen.width176() - 16)) {
                graphics.text(font, line, x + 8, lineY, 0xFF7A2020, false);
                lineY += 10;
            }
        }

        if (overBack) {
            graphics.setTooltipForNextFrame(font, List.of(Component.translatable("gui.true_backpacks.back")),
                    java.util.Optional.empty(), mouseX, mouseY);
        } else if (hovered != null) {
            graphics.setTooltipForNextFrame(font, tooltip(menu, hovered), java.util.Optional.empty(), mouseX, mouseY);
        }
    }

    private static void extractRow(BackpackScreen screen, GuiGraphicsExtractor graphics, Font font, BackpackMenu menu,
                                   BackpackDesign design, boolean hovered) {
        int x = rowX(screen);
        int y = rowY(screen, design);
        boolean unlocked = menu.progress(design) >= design.target();
        boolean current = design == menu.design();
        graphics.fill(x, y, x + ROW_W, y + ROW_H, current ? 0xFFFFFFFF : 0xFF373737);
        graphics.fill(x + 1, y + 1, x + ROW_W - 1, y + ROW_H - 1, hovered && unlocked ? 0xFF9C9C9C : 0xFF8B8B8B);
        graphics.item(new ItemStack(BackpackItems.get(design)), x + 2, y + 2);
        if (!unlocked) {
            graphics.fill(x + 2, y + 2, x + 18, y + 18, 0x608B8B8B);
        }
        Component name = Component.translatable("design.true_backpacks." + design.id());
        graphics.text(font, name, x + 21, y + (unlocked ? 6 : 3), unlocked ? 0xFFFFFFFF : 0xFFD0D0D0, unlocked);
        if (!unlocked) {
            int barX = x + 21;
            int barY = y + 13;
            int barW = ROW_W - 21 - 20;
            graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF373737);
            int filled = barW * menu.progress(design) / design.target();
            graphics.fill(barX, barY, barX + filled, barY + 3, 0xFF40D040);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BackpackScreen.lockSprite(), x + ROW_W - 18, y + 2, 16, 16, 0.8F);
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
        return lines;
    }

    static void click(BackpackScreen screen, double mx, double my) {
        if (inside(mx, my, screen.left() + BACK_X - 2, screen.top() + BACK_Y - 2, 13, 11)) {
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
