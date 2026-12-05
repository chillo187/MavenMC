package net.mavenmc.modmenu.client.screen;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.mavenmc.modmenu.catalog.Badge;
import net.mavenmc.modmenu.catalog.ModInfo;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

/** Scrollable list of mods with icon, name, version, badges and summary. */
final class ModListWidget extends ObjectSelectionList<ModListWidget.Entry> {
    static final int ROW_HEIGHT = 36;
    private final ModIconCache icons;
    private final Consumer<ModInfo> onSelect;
    private final Set<String> restartPending;

    ModListWidget(Minecraft minecraft, int x, int y, int width, int height, ModIconCache icons,
                  Set<String> restartPending, Consumer<ModInfo> onSelect) {
        super(minecraft, width, height, y, ROW_HEIGHT);
        this.setX(x);
        this.icons = icons;
        this.restartPending = restartPending;
        this.onSelect = onSelect;
    }

    void show(List<ModInfo> mods, String selectedId) {
        this.replaceEntries(mods.stream().map(Entry::new).toList());
        Entry selected = this.children().stream()
                .filter(entry -> entry.mod.id().equals(selectedId))
                .findFirst()
                .orElse(this.children().isEmpty() ? null : this.children().getFirst());
        this.setSelected(selected);
        this.setScrollAmount(0);
    }

    @Override
    public void setSelected(Entry entry) {
        super.setSelected(entry);
        this.onSelect.accept(entry == null ? null : entry.mod);
    }

    @Override
    public int getRowWidth() {
        return this.getWidth() - 14;
    }

    @Override
    protected int scrollBarX() {
        return this.getX() + this.getWidth() - 6;
    }

    final class Entry extends ObjectSelectionList.Entry<Entry> {
        private final ModInfo mod;

        Entry(ModInfo mod) {
            this.mod = mod;
        }

        ModInfo mod() {
            return this.mod;
        }

        @Override
        public void extractContent(GuiGraphicsExtractor graphics, int mouseX, int mouseY, boolean hovered, float delta) {
            Font font = ModListWidget.this.minecraft.font;
            int x = this.getContentX();
            int y = this.getContentY();
            int iconSize = Math.min(32, this.getContentHeight());
            drawIcon(graphics, font, x, y, iconSize);

            int textX = x + iconSize + 4;
            int textWidth = this.getContentRight() - textX;
            graphics.text(font, font.plainSubstrByWidth(mod.name(), textWidth), textX, y + 1, 0xFFFFFFFF, true);

            int lineX = textX;
            String version = font.plainSubstrByWidth(mod.version(), Math.max(0, textWidth / 2));
            graphics.text(font, version, lineX, y + 12, 0xFF9AA1AE, false);
            lineX += font.width(version) + 6;
            for (Badge badge : Badge.values()) {
                if (mod.has(badge) && lineX < this.getContentRight()) {
                    String label = Component.translatable("true_modmenu.badge." + badge.name().toLowerCase(java.util.Locale.ROOT)).getString();
                    graphics.text(font, label, lineX, y + 12, badgeColor(badge), false);
                    lineX += font.width(label) + 6;
                }
            }
            if (ModListWidget.this.restartPending.contains(mod.id()) && lineX < this.getContentRight()) {
                graphics.text(font, Component.translatable("true_modmenu.badge.restart").getString(), lineX, y + 12, 0xFFFFD166, false);
            }
            graphics.text(font, font.plainSubstrByWidth(mod.summary(), textWidth), textX, y + 23, 0xFF808080, false);
        }

        private void drawIcon(GuiGraphicsExtractor graphics, Font font, int x, int y, int size) {
            var icon = ModListWidget.this.icons.get(mod);
            if (icon.isPresent()) {
                ModIconCache.Icon i = icon.get();
                graphics.blit(RenderPipelines.GUI_TEXTURED, i.texture(), x, y, 0.0F, 0.0F, size, size,
                        i.width(), i.height(), i.width(), i.height());
            } else {
                graphics.fill(x, y, x + size, y + size, 0xFF2A2E37);
                String letter = mod.name().substring(0, 1).toUpperCase(java.util.Locale.ROOT);
                graphics.centeredText(font, letter, x + size / 2, y + (size - font.lineHeight) / 2 + 1, 0xFFCCCCCC);
            }
        }

        private static int badgeColor(Badge badge) {
            return switch (badge) {
                case TRUE -> 0xFF22D3EE;
                case SYSTEM -> 0xFFB985FA;
                case CLIENT -> 0xFF7DD3FC;
                case LIBRARY -> 0xFFA3A3A3;
                case DEPRECATED -> 0xFFF87171;
            };
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            ModListWidget.this.setSelected(this);
            return true;
        }

        @Override
        public Component getNarration() {
            return Component.literal(mod.name());
        }
    }
}
