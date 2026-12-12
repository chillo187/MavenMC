package net.mavenmc.enchanting.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Consumer;
import net.mavenmc.enchanting.client.tooltip.EnchantmentLines;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Enchantment descriptions directly under each enchantment line (spec 3.1). Why a mixin: Fabric's
 * {@code ItemTooltipCallback} only sees the finished tooltip, where an enchantment line can no longer be told
 * apart from other lines; this method is the only place that knows which enchantment a line belongs to
 * (same hook as the Enchantment Descriptions mod). Client only.
 */
@Mixin(ItemEnchantments.class)
abstract class ItemEnchantmentsMixin {
    @ModifyVariable(method = "addToTooltip", at = @At("HEAD"), argsOnly = true)
    private Consumer<Component> trueEnchanting$wrapConsumer(Consumer<Component> consumer) {
        return new EnchantmentLines(consumer);
    }

    @WrapOperation(method = "addToTooltip", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;getFullname(Lnet/minecraft/core/Holder;I)Lnet/minecraft/network/chat/Component;"))
    private Component trueEnchanting$describe(Holder<Enchantment> enchantment, int level, Operation<Component> original,
                                              @Local(argsOnly = true) Consumer<Component> consumer,
                                              @Local(argsOnly = true) DataComponentGetter components) {
        Component name = original.call(enchantment, level);
        if (consumer instanceof EnchantmentLines lines) {
            boolean book = components.get(DataComponents.STORED_ENCHANTMENTS) == (Object) this;
            return lines.name(enchantment, name, book);
        }
        return name;
    }

    @Inject(method = "addToTooltip", at = @At("TAIL"))
    private void trueEnchanting$finish(Item.TooltipContext context, Consumer<Component> consumer, TooltipFlag flag,
                                       DataComponentGetter components, CallbackInfo ci,
                                       @Local(argsOnly = true) Consumer<Component> wrapped) {
        if (wrapped instanceof EnchantmentLines lines) {
            lines.finish();
        }
    }
}
