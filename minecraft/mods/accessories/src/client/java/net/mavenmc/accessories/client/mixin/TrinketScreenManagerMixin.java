package net.mavenmc.accessories.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.mavenmc.accessories.client.AccessorySidebar;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification (owner request 2026-12-07, like the Accessories mod): the "Toggle Visibility" button is shown on
 * every accessory slot at all times (Trinkets shows it only on filled slots with a rendered item), as an 8x8 button on
 * the slot's top-right corner with the Accessories sprites. Drawing, hover and click area move together. Checked
 * against the bundled jar; {@code defaultRequire = 1}.
 */
@Mixin(targets = "eu.pb4.trinkets.impl.client.TrinketScreenManager")
public abstract class TrinketScreenManagerMixin {
    private static final String CAN_HIDE = "Leu/pb4/trinkets/impl/client/TrinketScreenManager;"
            + "canHideEquipment(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)Z";

    @Redirect(method = {"drawSlotExtrasCommonTail", "handleModifiedSlotClick"},
            at = @At(value = "INVOKE", target = CAN_HIDE))
    private static boolean trueAccessories$everySlot(ItemStack stack, ItemStack ghost) {
        return AccessorySidebar.visibilityTogglesEnabled();
    }

    @WrapOperation(method = "drawSlotExtrasCommonTail", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/WidgetSprites;get(ZZ)Lnet/minecraft/resources/Identifier;"))
    private static Identifier trueAccessories$sprite(WidgetSprites sprites, boolean visible, boolean hovered,
            Operation<Identifier> original, @Local(argsOnly = true) Slot slot,
            @Local(argsOnly = true, ordinal = 0) int left, @Local(argsOnly = true, ordinal = 1) int top,
            @Local(argsOnly = true, ordinal = 2) int mouseX, @Local(argsOnly = true, ordinal = 3) int mouseY) {
        return AccessorySidebar.visibilitySprite(visible,
                AccessorySidebar.isAtVisibilityToggle(left, top, slot, mouseX, mouseY));
    }

    @WrapOperation(method = "drawSlotExtrasCommonTail", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIII)V"))
    private static void trueAccessories$place(GuiGraphicsExtractor graphics, RenderPipeline pipeline, Identifier sprite,
            int x, int y, int width, int height, int color, Operation<Void> original,
            @Local(argsOnly = true) Slot slot) {
        original.call(graphics, pipeline, sprite, slot.x + AccessorySidebar.TOGGLE_X, slot.y + AccessorySidebar.TOGGLE_Y,
                AccessorySidebar.TOGGLE_SIZE, AccessorySidebar.TOGGLE_SIZE, color);
    }

    @Inject(method = "isAtVisiblityToggle", at = @At("HEAD"), cancellable = true)
    private static void trueAccessories$clickArea(int left, int top, Slot slot, double mouseX, double mouseY,
            CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(AccessorySidebar.isAtVisibilityToggle(left, top, slot, mouseX, mouseY));
    }
}
