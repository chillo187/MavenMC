package net.mavenmc.weapons.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.mavenmc.weapons.client.RangedChecks;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * First person: our crossbows get the vanilla crossbow's charge and aim transforms (vanilla checks
 * {@code Items.CROSSBOW}).
 *
 * <p>Mixin justification: no Fabric API hook; only the crossbow item check is widened to our crossbows.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class FirstPersonHandsAndItemsRendererMixin {
    @WrapOperation(method = "submitArmWithItem",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private boolean trueWeapons$ourCrossbows(ItemStack stack, Object item, Operation<Boolean> original) {
        return original.call(stack, item) || RangedChecks.actsAs(stack, item);
    }
}
