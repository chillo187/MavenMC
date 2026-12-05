package net.mavenmc.hud.client.modules;

import net.mavenmc.hud.config.HudConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Ammo HUD (spec H5): arrows in the inventory by kind (normal, spectral, tipped) and firework rockets for
 * crossbows, side by side in one row right of the hotbar. Fixed width, so the row does not move when a kind
 * appears or disappears. By default only shown while a bow or crossbow is held.
 */
public final class AmmoModule extends ItemListModule {
    private static final Item[] KINDS = {Items.ARROW, Items.SPECTRAL_ARROW, Items.TIPPED_ARROW, Items.FIREWORK_ROCKET};
    private final int[] counts = new int[KINDS.length];
    private final ItemStack[] firstStacks = new ItemStack[KINDS.length];
    private final String[] countTexts = new String[KINDS.length];
    private final int[] lastCounts = {-1, -1, -1, -1};

    public AmmoModule() {
        super(HudConfig.AMMO, "true_hud.module.ammo", KINDS.length);
    }

    @Override
    int collect(Minecraft minecraft, HudConfig config) {
        Item main = minecraft.player.getMainHandItem().getItem();
        Item off = minecraft.player.getOffhandItem().getItem();
        boolean bow = main instanceof BowItem || off instanceof BowItem;
        boolean crossbow = main instanceof CrossbowItem || off instanceof CrossbowItem;
        if (config.ammoOnlyWithWeapon() && !bow && !crossbow) {
            return 0;
        }
        boolean showFireworks = crossbow || !config.ammoOnlyWithWeapon();

        for (int k = 0; k < KINDS.length; k++) {
            counts[k] = 0;
            firstStacks[k] = null;
        }
        Inventory inventory = minecraft.player.getInventory();
        NonNullList<ItemStack> items = inventory.getNonEquipmentItems();
        for (int i = 0; i < items.size(); i++) {
            count(items.get(i));
        }
        count(minecraft.player.getOffhandItem());

        int rows = 0;
        for (int k = 0; k < KINDS.length; k++) {
            if (counts[k] == 0 || (KINDS[k] == Items.FIREWORK_ROCKET && !showFireworks)) {
                continue;
            }
            if (counts[k] != lastCounts[k]) {
                lastCounts[k] = counts[k];
                countTexts[k] = Integer.toString(counts[k]);
            }
            setTextRow(rows++, firstStacks[k], countTexts[k]);
        }
        return rows;
    }

    private void count(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        Item item = stack.getItem();
        for (int k = 0; k < KINDS.length; k++) {
            if (item == KINDS[k]) {
                counts[k] += stack.getCount();
                if (firstStacks[k] == null) {
                    firstStacks[k] = stack;
                }
                return;
            }
        }
    }

    /** Width of one cell (icon + count) in the row. */
    static final int CELL = HudConfig.AMMO_WIDTH / 4;

    @Override
    public int width(Minecraft minecraft) {
        return HudConfig.AMMO_WIDTH;
    }

    @Override
    public int height(Minecraft minecraft) {
        return 16;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
        for (int i = 0; i < count; i++) {
            drawRow(graphics, minecraft, i, i * CELL, 0, i * CELL + 18, textColor);
        }
    }
}
