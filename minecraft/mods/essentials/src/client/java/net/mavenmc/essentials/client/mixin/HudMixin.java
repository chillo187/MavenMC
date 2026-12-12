package net.mavenmc.essentials.client.mixin;

import net.mavenmc.essentials.client.food.FoodHud;
import net.mavenmc.essentials.client.gameplay.BarDisplays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: the food values (package G1, port of AppleSkin) draw exactly on vanilla's hunger and heart icons,
 * whose position and shaking are only known inside vanilla's drawing; the Fabric HUD API places whole bars only. Same
 * hooks as AppleSkin, so both behave alike. Armor and hearts above 20 (package G2) hand vanilla the values of the one
 * visible row, so vanilla still draws every icon (and lays out the rows) itself.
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
        BarDisplays.afterHearts(graphics, player, left, top, regeneratingHeartIndex);
    }

    private static final String HEARTS =
            "Lnet/minecraft/client/gui/Hud;extractHearts(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;IIIIFIIIZ)V";

    /** Max health the hearts are laid out for (local 11 of extractPlayerHealth, used for the rows and the hearts). */
    @ModifyVariable(method = "extractPlayerHealth", at = @At("STORE"), index = 11)
    private float trueEssentials$maxHealth(float maxHealth) {
        Player player = Minecraft.getInstance().player;
        return player == null ? maxHealth : BarDisplays.maxHealth(player, maxHealth);
    }

    @ModifyArg(method = "extractPlayerHealth", at = @At(value = "INVOKE", target = HEARTS), index = 7)
    private int trueEssentials$health(int health) {
        Player player = Minecraft.getInstance().player;
        return player == null ? health : BarDisplays.heartValue(player, health);
    }

    @ModifyArg(method = "extractPlayerHealth", at = @At(value = "INVOKE", target = HEARTS), index = 8)
    private int trueEssentials$displayHealth(int displayHealth) {
        Player player = Minecraft.getInstance().player;
        return player == null ? displayHealth : BarDisplays.heartValue(player, displayHealth);
    }

    /** Armor value vanilla draws (local 6 of extractArmor). */
    @ModifyVariable(method = "extractArmor", at = @At("STORE"), index = 6)
    private static int trueEssentials$armor(int armor) {
        return BarDisplays.armorValue(armor);
    }

    @Inject(method = "extractArmor", at = @At("RETURN"))
    private static void trueEssentials$afterArmor(GuiGraphicsExtractor graphics, Player player, int top, int rows, int rowHeight, int left,
                                                  CallbackInfo ci) {
        BarDisplays.afterArmor(graphics, player, top, rows, rowHeight, left);
    }
}
