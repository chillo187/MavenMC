package net.mavenmc.backpacks.mixin;

import net.mavenmc.backpacks.BackpackInventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: bows and crossbows should find ammunition in the worn backpack (owner decision 2026-12-06);
 * Fabric API has no hook for the ammunition search. Injected after the vanilla hand and inventory search found
 * nothing and before the creative fallback, so the inventory still comes first.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "getProjectile",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;hasInfiniteMaterials()Z"),
            cancellable = true)
    private void trueBackpacks$ammoFromBackpack(ItemStack weapon, CallbackInfoReturnable<ItemStack> cir) {
        ItemStack ammo = BackpackInventory.findAmmo((Player) (Object) this,
                ((ProjectileWeaponItem) weapon.getItem()).getAllSupportedProjectiles());
        if (!ammo.isEmpty()) {
            cir.setReturnValue(ammo);
        }
    }
}
