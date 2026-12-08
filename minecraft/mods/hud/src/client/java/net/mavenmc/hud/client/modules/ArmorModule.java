package net.mavenmc.hud.client.modules;

import net.mavenmc.hud.client.TrueHudClient;
import net.mavenmc.hud.config.HudConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/**
 * Armor HUD (spec H2). Default "beside the hotbar" in the layout of the owner's reference (2026-12-08):
 * left of the hotbar from top to bottom main hand, helmet, chestplate and the quiver (all arrows, also from
 * other mods' ammo sources); right of the hotbar off hand, leggings, boots. Icons at the outer edge, text
 * towards the hotbar. Empty slots are drawn as a black outline. Alternative: one column with the worn armor.
 */
public final class ArmorModule extends ItemListModule {
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** Row indices of the split layout. */
    private static final int MAIN = 0;
    private static final int HEAD = 1;
    private static final int CHEST = 2;
    private static final int QUIVER = 3;
    private static final int OFF = 4;
    private static final int LEGS = 5;
    private static final int FEET = 6;
    private static final int ROWS_LEFT = 4;

    /** Vanilla empty-slot outlines (owner decision 2026-12-08: originals, no own drawings), tinted black. */
    private static final Identifier[] OUTLINES = {
            vanilla("sword"), vanilla("helmet"), vanilla("chestplate"), null,
            vanilla("shield"), vanilla("leggings"), vanilla("boots")};
    private static final int OUTLINE_TINT = 0xE0000000;
    private static final Identifier QUIVER_SPRITE = sprite("quiver");

    /** Vanilla hotbar width in GUI pixels; the split layout leaves this space free in the middle. */
    static final int HOTBAR_WIDTH = 182;
    static final int GAP = 4;

    private boolean split;
    private int sideWidth;
    private int lastArrows = -1;
    private String arrowText = "0";

    public ArmorModule() {
        super(HudConfig.ARMOR, "true_hud.module.armor", 7);
    }

    private static Identifier vanilla(String slot) {
        return Identifier.fromNamespaceAndPath("minecraft", "container/slot/" + slot);
    }

    private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath(HudConfig.MOD_ID, "hud/" + name);
    }

    @Override
    int collect(Minecraft minecraft, HudConfig config) {
        split = config.armorBesideHotbar();
        if (split) {
            setDurabilityRow(MAIN, minecraft.player.getMainHandItem(), config);
            setDurabilityRow(HEAD, minecraft.player.getItemBySlot(EquipmentSlot.HEAD), config);
            setDurabilityRow(CHEST, minecraft.player.getItemBySlot(EquipmentSlot.CHEST), config);
            setDurabilityRow(OFF, minecraft.player.getOffhandItem(), config);
            setDurabilityRow(LEGS, minecraft.player.getItemBySlot(EquipmentSlot.LEGS), config);
            setDurabilityRow(FEET, minecraft.player.getItemBySlot(EquipmentSlot.FEET), config);
            int arrows = AmmoCounter.countArrows(minecraft);
            if (arrows != lastArrows) {
                lastArrows = arrows;
                arrowText = Integer.toString(arrows);
            }
            setTextRow(QUIVER, ItemStack.EMPTY, arrowText);
            // Fixed width (widest possible value), so nothing moves when a value gets a digit more (owner check).
            sideWidth = 18 + Math.max(minecraft.font.width("100%"), minecraft.font.width("9999"));
            return texts.length;
        }
        int rows = 0;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = minecraft.player.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                setDurabilityRow(rows++, stack, config);
            }
        }
        return rows;
    }

    private boolean splitNow() {
        return split && TrueHudClient.config().armorBesideHotbar();
    }

    @Override
    public int width(Minecraft minecraft) {
        return splitNow() ? HOTBAR_WIDTH + 2 * (GAP + sideWidth) : super.width(minecraft);
    }

    @Override
    public int height(Minecraft minecraft) {
        return splitNow() ? ROWS_LEFT * ROW - 1 : super.height(minecraft);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
        if (!splitNow()) {
            super.render(graphics, minecraft, textColor);
            return;
        }
        int width = width(minecraft);
        // Left: icon at the outer edge, text towards the hotbar.
        for (int row = MAIN; row <= CHEST; row++) {
            slot(graphics, minecraft, row, 0, row * ROW, 18, textColor);
        }
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, QUIVER_SPRITE, 0, QUIVER * ROW, 16, 16);
        graphics.text(minecraft.font, arrowText, 18, QUIVER * ROW + 4, textColor, true);
        // Right: icon at the outer edge, text right-aligned towards the hotbar.
        int iconX = width - 16;
        for (int row = OFF; row <= FEET; row++) {
            int y = (row - OFF) * ROW;
            slot(graphics, minecraft, row, iconX, y, iconX - 2 - minecraft.font.width(texts[row]), textColor);
        }
    }

    /** An equipped item with its durability, or the black outline of the empty slot. */
    private void slot(GuiGraphicsExtractor graphics, Minecraft minecraft, int row, int iconX, int y, int textX, int textColor) {
        if (stacks[row] == null || stacks[row].isEmpty()) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, OUTLINES[row], iconX, y, 16, 16, OUTLINE_TINT);
            return;
        }
        drawRow(graphics, minecraft, row, iconX, y, textX, textColor);
    }

    @Override
    public boolean hasContent(Minecraft minecraft) {
        return splitNow() || super.hasContent(minecraft);
    }
}
