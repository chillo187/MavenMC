package net.mavenmc.hud.client.modules;

import net.mavenmc.hud.client.TrueHudClient;
import net.mavenmc.hud.config.HudConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Armor HUD (spec H2): worn armor with durability, warning blink when low. Default "beside the hotbar" like
 * the owner's reference: helmet and chestplate left of the hotbar, leggings and boots right of it, text
 * towards the hotbar. Alternative: one column.
 */
public final class ArmorModule extends ItemListModule {
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    /** Vanilla hotbar width in GUI pixels; the split layout leaves this space free in the middle. */
    static final int HOTBAR_WIDTH = 182;
    static final int GAP = 4;

    private boolean split;
    private int leftWidth;
    private int rightWidth;

    public ArmorModule() {
        super(HudConfig.ARMOR, "true_hud.module.armor", SLOTS.length);
    }

    @Override
    int collect(Minecraft minecraft, HudConfig config) {
        split = config.armorBesideHotbar();
        if (split) {
            boolean any = false;
            for (int i = 0; i < SLOTS.length; i++) {
                ItemStack stack = minecraft.player.getItemBySlot(SLOTS[i]);
                setDurabilityRow(i, stack, config);
                any |= !stack.isEmpty();
            }
            leftWidth = sideWidth(minecraft, 0, 1);
            rightWidth = sideWidth(minecraft, 2, 3);
            return any ? SLOTS.length : 0;
        }
        int rows = 0;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = minecraft.player.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                setDurabilityRow(rows++, stack, config);
            }
        }
        return rows;
    }

    private int sideWidth(Minecraft minecraft, int first, int second) {
        int text = Math.max(minecraft.font.width(texts[first]), minecraft.font.width(texts[second]));
        return text == 0 ? 16 : 18 + text;
    }

    private boolean splitNow() {
        return split && TrueHudClient.config().armorBesideHotbar();
    }

    /** Width of one side column in the split layout (both sides use the wider one, so the hotbar stays centred). */
    private int side() {
        return Math.max(leftWidth, rightWidth);
    }

    @Override
    public int width(Minecraft minecraft) {
        return splitNow() ? HOTBAR_WIDTH + 2 * (GAP + side()) : super.width(minecraft);
    }

    @Override
    public int height(Minecraft minecraft) {
        return splitNow() ? 2 * ROW - 1 : super.height(minecraft);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
        if (!splitNow()) {
            super.render(graphics, minecraft, textColor);
            return;
        }
        int width = width(minecraft);
        // Left: icon at the outer edge, text towards the hotbar.
        drawRow(graphics, minecraft, 0, 0, 0, 18, textColor);
        drawRow(graphics, minecraft, 1, 0, ROW, 18, textColor);
        // Right: icon at the outer edge, text right-aligned towards the hotbar.
        int iconX = width - 16;
        drawRow(graphics, minecraft, 2, iconX, 0, iconX - 2 - minecraft.font.width(texts[2]), textColor);
        drawRow(graphics, minecraft, 3, iconX, ROW, iconX - 2 - minecraft.font.width(texts[3]), textColor);
    }
}
