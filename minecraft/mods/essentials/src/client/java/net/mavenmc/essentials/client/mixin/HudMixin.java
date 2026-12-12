package net.mavenmc.essentials.client.mixin;

import net.mavenmc.essentials.client.food.FoodHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: the food values (package G1, port of AppleSkin) draw exactly on vanilla's hunger and heart icons,
 * whose position and shaking are only known inside vanilla's drawing; the Fabric HUD API places whole bars only. Same
 * hooks as AppleSkin, so both behave alike.
 */
@Mixin(Hud.class)
public abstract class HudMixin {
    @Inject(method = "extractFood", at = @At("HEAD"))
    private void trueEssentials$beforeFood(GuiGraphicsExtractor graphics, Player player, int top, int right, CallbackInfo ci) {
        FoodHud.beforeFood(graphics, player, top, right);
    }

    @Inject(method = "extractFood", at = @At("RETURN"))
    private void trueEssentials$afterFood(GuiGraphicsExtractor graphics, Player player, int top, int right, CallbackInfo ci) {
        FoodHud.afterFood(graphics, player, top, right);
    }

    @Inject(method = "extractHearts", at = @At("RETURN"))
    private void trueEssentials$afterHearts(GuiGraphicsExtractor graphics, Player player, int left, int top, int lines, int regeneratingHeartIndex,
                                            float maxHealth, int lastHealth, int health, int absorption, boolean blinking, CallbackInfo ci) {
        FoodHud.afterHearts(graphics, player, left, top);
    }
}
