package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.BackpackInventory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: ammunition from the worn backpack is a copy of the backpack contents; after the weapon shrank
 * it, the new count has to be written back into the backpack item. Fabric API has no hook after ammunition use.
 */
@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemMixin {
    @Inject(method = "useAmmo", at = @At("RETURN"))
    private static void trueBackpacks$writeBackAmmo(ItemStack weapon, ItemStack ammo, LivingEntity shooter, boolean multishot,
            CallbackInfoReturnable<ItemStack> cir) {
        if (shooter instanceof Player player) {
            BackpackInventory.afterAmmoUse(player, ammo);
        }
    }
}
