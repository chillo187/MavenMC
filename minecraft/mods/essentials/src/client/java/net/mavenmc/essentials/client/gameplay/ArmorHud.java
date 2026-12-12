package net.mavenmc.essentials.client.gameplay;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Armor above 20 (package G2): a gold outline on the vanilla armor icons, in the colours of AppleSkin's saturation
 * outline on the hunger bar; the icons themselves stay vanilla. Each 2 points above 20 outline one more icon.
 */
public final class ArmorHud {
    private static final Identifier OUTLINE_FULL = TrueEssentials.id("hud/armor_outline_full");
    private static final Identifier OUTLINE_HALF = TrueEssentials.id("hud/armor_outline_half");
    private static final int ICONS = 10;

    private ArmorHud() {
    }

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.ARMOR_BAR, TrueEssentials.id("golden_armor"), (graphics, delta) -> armor(graphics));
    }

    private static void armor(GuiGraphicsExtractor graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.getCameraEntity() instanceof Player player) || player.getAbilities().invulnerable) {
            return;
        }
        int armor = player.getArmorValue() - 20;
        if (armor <= 0 || !TrueEssentialsClient.CONFIG.get().gameplay().goldenArmor()) {
            return;
        }
        int health = Mth.ceil(Math.max((float) player.getAttributeValue(Attributes.MAX_HEALTH), player.getHealth())
                + player.getAbsorptionAmount());
        int rows = Mth.ceil(health / 2.0F / 10.0F);
        int rowHeight = Math.max(10 - (rows - 2), 3);
        int left = graphics.guiWidth() / 2 - 91;
        int y = graphics.guiHeight() - 39 - (rows - 1) * rowHeight - 10;
        for (int i = 0; i < ICONS; i++) {
            int x = left + i * 8;
            if (i * 2 + 1 < armor) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, OUTLINE_FULL, x, y, 9, 9);
            } else if (i * 2 + 1 == armor) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, OUTLINE_HALF, x, y, 9, 9);
            }
        }
    }
}
