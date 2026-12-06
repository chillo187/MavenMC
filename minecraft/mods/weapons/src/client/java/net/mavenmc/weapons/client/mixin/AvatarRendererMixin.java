package net.mavenmc.weapons.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.mavenmc.weapons.client.RangedChecks;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A charged crossbow of ours is held aimed with both arms (vanilla's CROSSBOW_HOLD pose checks {@code Items.CROSSBOW}).
 *
 * <p>Mixin justification: Fabric API has no arm-pose hook; only the crossbow item check is widened.
 */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @WrapOperation(method = "getArmPose(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/client/model/HumanoidModel$ArmPose;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private static boolean trueWeapons$ourCrossbows(ItemStack stack, Object item, Operation<Boolean> original) {
        return original.call(stack, item) || RangedChecks.actsAs(stack, item);
    }
}
