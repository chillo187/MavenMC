package net.mavenmc.hud.client.modules;

import net.mavenmc.hud.api.HudModule;
import net.mavenmc.hud.client.TrueHudClient;
import net.mavenmc.hud.config.HudConfig;
import net.mavenmc.hud.layout.ModuleLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Inventory HUD (spec H1): the 27 main inventory slots (without hotbar and armor) with counts. Layout 9×3 or
 * 3×9, normal (18 px slots with frames) or compact (16 px, no gaps). Hidden while an inventory screen is open.
 */
public final class InventoryModule implements HudModule {
    /** Main inventory slots in {@code Inventory#getNonEquipmentItems()}: 9–35 (0–8 is the hotbar). */
    private static final int FIRST_SLOT = 9;
    private static final int SLOTS = 27;
    private static final int SLOT_FRAME = 0x30FFFFFF;

    @Override
    public String id() {
        return HudConfig.INVENTORY;
    }

    @Override
    public Component name() {
        return Component.translatable("true_hud.module.inventory");
    }

    @Override
    public ModuleLayout defaultLayout() {
        return HudConfig.BUILT_IN_DEFAULTS.get(HudConfig.INVENTORY);
    }

    @Override
    public boolean hasContent(Minecraft minecraft) {
        return minecraft.player != null && !(minecraft.gui.screen() instanceof AbstractContainerScreen<?>);
    }

    private static int columns(HudConfig config) {
        return config.inventoryLayout() == HudConfig.InventoryLayout.HORIZONTAL ? 9 : 3;
    }

    private static int slotSize(HudConfig config) {
        return config.inventoryCompact() ? 16 : 18;
    }

    @Override
    public int width(Minecraft minecraft) {
        HudConfig config = TrueHudClient.config();
        return columns(config) * slotSize(config);
    }

    @Override
    public int height(Minecraft minecraft) {
        HudConfig config = TrueHudClient.config();
        return SLOTS / columns(config) * slotSize(config);
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
        HudConfig config = TrueHudClient.config();
        int columns = columns(config);
        int size = slotSize(config);
        int inset = config.inventoryCompact() ? 0 : 1;
        NonNullList<ItemStack> items = minecraft.player.getInventory().getNonEquipmentItems();
        for (int i = 0; i < SLOTS; i++) {
            int x = i % columns * size;
            int y = i / columns * size;
            if (!config.inventoryCompact()) {
                graphics.fill(x + 1, y + 1, x + size - 1, y + size - 1, SLOT_FRAME);
            }
            ItemStack stack = items.get(FIRST_SLOT + i);
            if (!stack.isEmpty()) {
                graphics.item(stack, x + inset, y + inset);
                graphics.itemDecorations(minecraft.font, stack, x + inset, y + inset);
            }
        }
    }
}
