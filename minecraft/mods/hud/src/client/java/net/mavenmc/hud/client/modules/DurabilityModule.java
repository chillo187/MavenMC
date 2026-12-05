package net.mavenmc.hud.client.modules;

import net.mavenmc.hud.config.HudConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;

/**
 * Durability HUD (spec H6): durability of the held tool or weapon; hidden for items without durability. Sits
 * left of the off-hand slot with a fixed width: text on the left, icon on the right (like the reference).
 */
public final class DurabilityModule extends ItemListModule {
    public DurabilityModule() {
        super(HudConfig.DURABILITY, "true_hud.module.durability", 1);
    }

    @Override
    int collect(Minecraft minecraft, HudConfig config) {
        ItemStack main = minecraft.player.getMainHandItem();
        if (main.isEmpty() || !main.isDamageableItem() || main.getMaxDamage() <= 0) {
            return 0;
        }
        setDurabilityRow(0, main, config);
        return 1;
    }

    @Override
    public int width(Minecraft minecraft) {
        return HudConfig.DURABILITY_WIDTH;
    }

    @Override
    public int height(Minecraft minecraft) {
        return 16;
    }

    @Override
    public void render(GuiGraphicsExtractor graphics, Minecraft minecraft, int textColor) {
        if (count == 0) {
            return;
        }
        int iconX = HudConfig.DURABILITY_WIDTH - 16;
        drawRow(graphics, minecraft, 0, iconX, 0, iconX - 2 - minecraft.font.width(texts[0]), textColor);
    }
}
