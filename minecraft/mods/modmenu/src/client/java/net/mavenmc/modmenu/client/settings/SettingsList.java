package net.mavenmc.modmenu.client.settings;

import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

/** Scrollable list of the True settings screen: category headings and one row per setting. */
final class SettingsList extends ContainerObjectSelectionList<SettingsList.Entry> {
    static final int ROW_HEIGHT = 24;
    static final int RESET_WIDTH = 50;
    private static final int LABEL_COLOR = 0xFFFFFFFF;
    private static final int CHANGED_COLOR = 0xFFB4F0FF;
    private static final int RESTART_COLOR = 0xFFFFD166;

    SettingsList(Minecraft minecraft, int width, int height, int y) {
        super(minecraft, width, height, y, ROW_HEIGHT);
    }

    @Override
    public int getRowWidth() {
        return Math.min(this.getWidth() - 32, 400);
    }

    abstract static class Entry extends ContainerObjectSelectionList.Entry<Entry> {
    }

    /** Heading of a category. */
    static final class CategoryEntry extends Entry {
        private final Font font;
        private final Component label;

        CategoryEntry(Font font, Component label) {
            this.font = font;
            this.label = label;
        }

        @Override
        public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float delta) {
            int y = this.getContentY() + (this.getContentHeight() - this.font.lineHeight) / 2 + 2;
            graphics.centeredText(this.font, this.label, this.getContentXMiddle(), y, LABEL_COLOR);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of();
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of();
        }
    }

    /**
     * One setting: label on the left, control and reset button on the right. The label turns light blue when
     * the value differs from the default; settings that need a restart get a {@code *} (yellow while a
     * restart is pending).
     */
    static final class SettingEntry extends Entry {
        private final Font font;
        private final Component label;
        private final boolean requiresRestart;
        private final AbstractWidget control;
        private final Button reset;
        private final BooleanSupplier changedFromDefault;
        private final BooleanSupplier restartPending;

        SettingEntry(Font font, Component label, boolean requiresRestart, AbstractWidget control, Button reset,
                     BooleanSupplier changedFromDefault, BooleanSupplier restartPending) {
            this.font = font;
            this.label = label;
            this.requiresRestart = requiresRestart;
            this.control = control;
            this.reset = reset;
            this.changedFromDefault = changedFromDefault;
            this.restartPending = restartPending;
        }

        @Override
        public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float delta) {
            int x = this.getContentX();
            int y = this.getContentY();
            int right = this.getContentRight();
            this.reset.setPosition(right - RESET_WIDTH, y);
            this.control.setPosition(right - RESET_WIDTH - 4 - this.control.getWidth(), y);
            boolean changed = this.changedFromDefault.getAsBoolean();
            this.reset.active = changed;

            int textY = y + (20 - this.font.lineHeight) / 2 + 1;
            int labelWidth = this.control.getX() - x - 6;
            String marker = this.requiresRestart ? " *" : "";
            String text = this.font.plainSubstrByWidth(this.label.getString(), labelWidth - this.font.width(marker));
            graphics.text(this.font, text, x, textY, changed ? CHANGED_COLOR : LABEL_COLOR, true);
            if (this.requiresRestart) {
                int color = this.restartPending.getAsBoolean() ? RESTART_COLOR : 0xFF9AA1AE;
                graphics.text(this.font, marker, x + this.font.width(text), textY, color, true);
            }

            this.control.extractRenderState(graphics, mouseX, mouseY, delta);
            this.reset.extractRenderState(graphics, mouseX, mouseY, delta);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(this.control, this.reset);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(this.control, this.reset);
        }
    }
}
