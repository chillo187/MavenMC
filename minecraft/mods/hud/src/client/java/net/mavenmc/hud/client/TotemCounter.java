package net.mavenmc.hud.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.mavenmc.hud.config.HudConfig;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Owner idea (2026-12-03): while a totem of undying is held in the off hand, the off-hand slot shows how many
 * totems the player carries in total. Drawn right after the vanilla hotbar at the vanilla off-hand slot
 * position (not movable, it belongs to the slot). Counted once per tick.
 */
public final class TotemCounter implements HudElement {
    private int totems;
    private String text = "";

    /** Recounts the totems; called once per client tick. */
    void tick(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.player.getOffhandItem().getItem() != Items.TOTEM_OF_UNDYING) {
            totems = 0;
            text = "";
            return;
        }
        int count = minecraft.player.getOffhandItem().getCount();
        NonNullList<ItemStack> items = minecraft.player.getInventory().getNonEquipmentItems();
        for (int i = 0; i < items.size(); i++) {
            ItemStack stack = items.get(i);
            if (stack.getItem() == Items.TOTEM_OF_UNDYING) {
                count += stack.getCount();
            }
        }
        if (count != totems) {
            totems = count;
            text = Integer.toString(count);
        }
    }

    /** Number of totems shown (0 = nothing shown); for the client game test. */
    public int shownTotems() {
        return totems;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        HudConfig config = TrueHudClient.config();
        if (totems <= 1 || !config.enabled() || !config.totemCountInOffhand() || minecraft.player == null
                || minecraft.player.isSpectator() || minecraft.gui.hud.isHidden()) {
            return;
        }
        // Vanilla hotbar layout: the off-hand slot sits on the side opposite to the main hand.
        int centre = graphics.guiWidth() / 2;
        int y = graphics.guiHeight() - 19;
        boolean leftSide = minecraft.options.mainHand().get() == HumanoidArm.RIGHT;
        int x = leftSide ? centre - 91 - 26 : centre + 91 + 10;
        graphics.itemDecorations(minecraft.font, minecraft.player.getOffhandItem(), x, y, text);
    }
}
