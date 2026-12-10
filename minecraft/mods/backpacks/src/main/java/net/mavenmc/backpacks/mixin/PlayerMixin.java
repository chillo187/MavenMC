package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.Quiver;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Quiver ammunition (M2). Justification: Fabric API has no hook for where bows and crossbows find their ammunition.
 * Injected where vanilla starts searching the inventory, i.e. after the arrows held in the hands and before the
 * inventory, which is exactly the order of spec section 13.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "getProjectile",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/item/ProjectileWeaponItem;getAllSupportedProjectiles()Ljava/util/function/Predicate;"),
            cancellable = true)
    private void trueBackpacks$ammoFromQuiver(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack ammo = Quiver.findAmmo((Player) (Object) this,
                ((ProjectileWeaponItem) weapon.getItem()).getAllSupportedProjectiles());
        if (!ammo.isEmpty()) {
            cir.setReturnValue(ammo);
        }
    }
}
