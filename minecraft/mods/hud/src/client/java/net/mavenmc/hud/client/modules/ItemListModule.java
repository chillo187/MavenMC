package net.mavenmc.hud.client.modules;

import net.mavenmc.hud.api.HudModule;
import net.mavenmc.hud.client.TrueHudClient;
import net.mavenmc.hud.config.HudConfig;
import net.mavenmc.hud.layout.Durability;
import net.mavenmc.hud.layout.ModuleLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Base for modules that show a short column of items with a text next to each (durability or count). Values
 * are collected once per tick into fixed arrays; {@link #render} only draws them.
 */
abstract class ItemListModule implements HudModule {
    static final int ROW = 17;
    private static final int LOW_OVERLAY = 0x70FF2020;

    private final String id;
    private final String nameKey;
    protected final ItemStack[] stacks;
    protected final String[] texts;
    protected final int[] colors;
    protected final boolean[] low;
    protected int count;
    private int textWidth;

    ItemListModule(String id, String nameKey, int maxRows) {
        this.id = id;
        this.nameKey = nameKey;
        this.stacks = new ItemStack[maxRows];
        this.texts = new String[maxRows];
        this.colors = new int[maxRows];
        this.low = new boolean[maxRows];
    }

    /** Fills {@link #stacks} (and, if wanted, texts/colours via {@link #setRow}) and returns the row count. */
    abstract int collect(Minecraft minecraft, HudConfig config);

    @Override
    public final String id() {
        return id;
    }

    @Override
    public final Component name() {
        return Component.translatable(nameKey);
    }

    @Override
    public final ModuleLayout defaultLayout() {
        return HudConfig.BUILT_IN_DEFAULTS.get(id);
    }

    @Override
    public final void tick(Minecraft minecraft) {
        count = minecraft.player == null ? 0 : collect(minecraft, TrueHudClient.config());
        int width = 0;
        for (int i = 0; i < count; i++) {
            if (!texts[i].isEmpty()) {
                width = Math.max(width, minecraft.font.width(texts[i]));
            }
        }
        textWidth = width;
    }

    /** Row with durability text and colour (for damageable items) or no text. */
    protected final void setDurabilityRow(int row, ItemStack stack, HudConfig config) {
        stacks[row] = stack;
        if (!stack.isEmpty() && stack.isDamageableItem() && stack.getMaxDamage() > 0) {
            int damage = stack.getDamageValue();
            int max = stack.getMaxDamage();
            texts[row] = Durability.text(config.durabilityStyle(), damage, max);
            colors[row] = Durability.color(damage, max);
            low[row] = Durability.isLow(damage, max, config.warnPercent());
        } else {
            texts[row] = "";
            colors[row] = 0;
            low[row] = false;
        }
    }

    /** Row with a plain text in the player's text colour (-1 = use it at render time). */
    protected final void setTextRow(int row, ItemStack stack, String text) {
        stacks[row] = stack;
        texts[row] = text;
        colors[row] = -1;
        low[row] = false;
    }

    @Override
    public boolean hasContent(Minecraft minecraft) {
        return count > 0;
    }

    @Override
    public int width(Minecraft minecraft) {
        return textWidth == 0 ? 16 : 18 + textWidth;
    }

    @Override
    public int height(Minecraft minecraft) {
        return Math.max(16, count * ROW - 1);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
        for (int i = 0; i < count; i++) {
            drawRow(graphics, minecraft, i, 0, i * ROW, 18, textColor);
        }
    }

    /** Whether warning items are currently in the "on" phase of their blink. */
    static boolean blinkOn() {
        return (System.currentTimeMillis() / 400L) % 2L == 0L;
    }

    /** Draws row {@code i}: item icon at (iconX, y), its text at (textX, y + 4). Empty rows draw nothing. */
    protected final void drawRow(GuiGraphicsExtractor graphics, Minecraft minecraft, int i, int iconX, int y, int textX, int textColor) {
        ItemStack stack = stacks[i];
        if (stack == null || stack.isEmpty()) {
            return;
        }
        if (low[i] && blinkOn()) {
            graphics.fill(iconX, y, iconX + 16, y + 16, LOW_OVERLAY);
        }
        graphics.item(stack, iconX, y);
        graphics.itemDecorations(minecraft.font, stack, iconX, y, "");
        if (!texts[i].isEmpty()) {
            graphics.text(minecraft.font, texts[i], textX, y + 4, colors[i] == -1 ? textColor : colors[i], true);
        }
    }
}
