package net.mavenmc.weapons.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.mavenmc.weapons.TieredBowItem;
import net.mavenmc.weapons.client.RangedChecks;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Bow zoom for our bows and longbows (vanilla zooms only for {@code Items.BOW}); the longbow zooms over its longer
 * draw time.
 *
 * <p>Mixin justification: Fabric API has no field-of-view hook; {@code getFieldOfViewModifier} checks the vanilla
 * bow item directly. Only that check and the 20-tick draw time are changed, and only for our bows.
 */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
    @WrapOperation(method = "getFieldOfViewModifier",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Ljava/lang/Object;)Z"))
    private boolean trueWeapons$zoomOurBows(ItemStack stack, Object item, Operation<Boolean> original) {
        return original.call(stack, item) || RangedChecks.actsAs(stack, item);
    }

    @ModifyConstant(method = "getFieldOfViewModifier", constant = @Constant(floatValue = 20.0F))
    private float trueWeapons$drawTicks(float ticks) {
        ItemStack using = ((AbstractClientPlayer) (Object) this).getUseItem();
        return using.getItem() instanceof TieredBowItem bow ? ticks * bow.drawTime() : ticks;
    }
}
