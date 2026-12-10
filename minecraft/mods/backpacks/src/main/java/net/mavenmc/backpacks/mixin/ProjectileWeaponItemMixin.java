package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.Quiver;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Writes quiver ammunition back after a shot (M2). Justification: the arrow stack handed out by {@link PlayerMixin}
 * is a copy from the quiver's item component; without this hook the shot arrow would never leave the quiver.
 */
@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemMixin {
    @Inject(method = "useAmmo", at = @At("RETURN"))
    private static void trueBackpacks$writeBackAmmo(ItemStack weapon, ItemStack ammo, LivingEntity shooter, boolean multishot,
            CallbackInfoReturnable<ItemStack> cir) {
        if (shooter instanceof Player player) {
            Quiver.afterAmmoUse(player, ammo);
        }
    }
}
