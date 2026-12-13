package net.mavenmc.enchanting.client;

import net.mavenmc.enchanting.effect.EffectMath;
import net.mavenmc.enchanting.effect.TrueEnchantments;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Smartstop and Glider (spec 3.5 #18, #19) for the own player while gliding. Flight movement is computed by the
 * client in vanilla, so the change is made there after each tick: Smartstop brakes while sneaking, Glider keeps
 * a little more height when sinking.
 */
final class ElytraControl {
    private ElytraControl() {
    }

    static void tick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || !player.isFallFlying()) {
            return;
        }
        ItemStack wings = player.getItemBySlot(EquipmentSlot.CHEST);
        Vec3 motion = player.getDeltaMovement();
        if (player.isShiftKeyDown() && TrueEnchantments.level(wings, TrueEnchantments.SMARTSTOP) > 0) {
            player.setDeltaMovement(motion.scale(EffectMath.SMARTSTOP_FACTOR));
            return;
        }
        int glider = TrueEnchantments.level(wings, TrueEnchantments.GLIDER);
        if (glider > 0 && motion.y < 0) {
            player.setDeltaMovement(motion.x, motion.y * EffectMath.gliderFactor(glider), motion.z);
        }
    }
}
