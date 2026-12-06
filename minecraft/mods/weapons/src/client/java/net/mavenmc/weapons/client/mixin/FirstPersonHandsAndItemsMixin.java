package net.mavenmc.weapons.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.mavenmc.weapons.client.RangedChecks;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * First person: which hands are drawn while using a bow or holding a charged crossbow (vanilla checks the vanilla
 * items).
 *
 * <p>Mixin justification: no Fabric API hook; only the bow/crossbow item checks are widened to our items.
 */
@Mixin(FirstPersonHandsAndItems.class)
abstract class FirstPersonHandsAndItemsMixin {
    @WrapOperation(method = {"evaluateWhichHandsToRender", "isChargedCrossbow"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private static boolean trueWeapons$ourRangedWeapons(ItemStack stack, Object item, Operation<Boolean> original) {
        return original.call(stack, item) || RangedChecks.actsAs(stack, item);
    }
}
