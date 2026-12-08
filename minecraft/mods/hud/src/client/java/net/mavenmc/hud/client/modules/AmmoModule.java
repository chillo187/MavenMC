package net.mavenmc.hud.client.modules;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.mavenmc.hud.api.AmmoSource;
import net.mavenmc.hud.client.TrueHudClient;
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
    /** Reused for the ammo sources of other mods (no new object per tick). */
    private final Consumer<ItemStack> counter = this::count;

    /** Extra stacks from other mods (API, since 0.2.0), e.g. a worn backpack. */
    private record Source(String provider, AmmoSource source) {
    }

    private static final List<Source> SOURCES = new CopyOnWriteArrayList<>();

    /** Adds an ammo source of another mod (called by the plugin loader). */
    public static void addSource(String provider, AmmoSource source) {
        SOURCES.add(new Source(provider, source));
    }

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
        for (Source source : SOURCES) {
            try {
                source.source().collect(minecraft, counter);
            } catch (RuntimeException e) {
                SOURCES.remove(source);
                TrueHudClient.LOGGER.error("[{}] Ammo source of mod '{}' failed and was switched off.",
                        HudConfig.MOD_ID, source.provider(), e);
            }
        }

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

    /** Total of one ammo kind from the last tick, 0 if none or hidden (for the client game test). */
    public int lastCount(Item kind) {
        for (int k = 0; k < KINDS.length; k++) {
            if (KINDS[k] == kind) {
                return counts[k];
            }
        }
        return 0;
    }

    private void count(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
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

    // ---- Arrow total for the quiver of the Armor HUD (reference layout, owner 2026-12-08) ----

    private static int arrowTotal;
    private static final Consumer<ItemStack> ARROW_COUNTER = stack -> {
        if (stack != null && !stack.isEmpty()
                && (stack.getItem() == Items.ARROW || stack.getItem() == Items.SPECTRAL_ARROW || stack.getItem() == Items.TIPPED_ARROW)) {
            arrowTotal += stack.getCount();
        }
    };

    /** All arrows the bow can use: inventory, off hand and the ammo sources of other mods (e.g. a backpack). */
    public static int countArrows(Minecraft minecraft) {
        arrowTotal = 0;
        NonNullList<ItemStack> items = minecraft.player.getInventory().getNonEquipmentItems();
        for (int i = 0; i < items.size(); i++) {
            ARROW_COUNTER.accept(items.get(i));
        }
        ARROW_COUNTER.accept(minecraft.player.getOffhandItem());
        for (Source source : SOURCES) {
            try {
                source.source().collect(minecraft, ARROW_COUNTER);
            } catch (RuntimeException e) {
                SOURCES.remove(source);
                TrueHudClient.LOGGER.error("[{}] Ammo source of mod '{}' failed and was switched off.",
                        HudConfig.MOD_ID, source.provider(), e);
            }
        }
        return arrowTotal;
    }
}
