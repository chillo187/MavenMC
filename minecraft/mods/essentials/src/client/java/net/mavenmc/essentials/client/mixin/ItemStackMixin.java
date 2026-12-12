package net.mavenmc.essentials.client.mixin;

import java.util.List;
import java.util.Optional;
import net.mavenmc.essentials.client.food.FoodTooltip;
import net.mavenmc.essentials.client.shulker.BoxTooltips;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: shulker boxes and ender chests have no tooltip image and no fill bar in vanilla, and Fabric API
 * has no hook to give an item of another mod or of vanilla one. The food values line (package G1, as AppleSkin) is
 * added at the end of the finished tooltip lines, after every other mod's lines. Client only; other items are left alone.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(method = "getTooltipImage", at = @At("HEAD"), cancellable = true)
    private void trueEssentials$boxTooltip(CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
        Optional<TooltipComponent> image = BoxTooltips.image((ItemStack) (Object) this);
        if (image != null) {
            cir.setReturnValue(image);
        }
    }

    @Inject(method = "isBarVisible", at = @At("HEAD"), cancellable = true)
    private void trueEssentials$boxBar(CallbackInfoReturnable<Boolean> cir) {
        if (BoxTooltips.barVisible((ItemStack) (Object) this)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "getBarWidth", at = @At("HEAD"), cancellable = true)
    private void trueEssentials$boxBarWidth(CallbackInfoReturnable<Integer> cir) {
        if (BoxTooltips.barVisible((ItemStack) (Object) this)) {
            cir.setReturnValue(BoxTooltips.barWidth((ItemStack) (Object) this));
        }
    }

    @Inject(method = "getBarColor", at = @At("HEAD"), cancellable = true)
    private void trueEssentials$boxBarColor(CallbackInfoReturnable<Integer> cir) {
        if (BoxTooltips.barVisible((ItemStack) (Object) this)) {
            cir.setReturnValue(BoxTooltips.barColor((ItemStack) (Object) this));
        }
    }

    @Inject(method = "getTooltipLines", at = @At("RETURN"))
    private void trueEssentials$foodLine(Item.TooltipContext context, Player player, TooltipFlag flag, CallbackInfoReturnable<List<Component>> cir) {
        FoodTooltip.addTo((ItemStack) (Object) this, flag, cir.getReturnValue());
    }
}
