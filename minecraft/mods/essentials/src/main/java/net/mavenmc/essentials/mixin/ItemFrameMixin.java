package net.mavenmc.essentials.mixin;

import net.mavenmc.essentials.building.ItemFrames;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin justification: a hidden frame must show up as soon as its item is taken out (and hide again when an item goes
 * in), however that happens – by hand, by an explosion or a command. Fabric API has no event for the item of a frame.
 */
@Mixin(ItemFrame.class)
public abstract class ItemFrameMixin {
    @Inject(method = "setItem(Lnet/minecraft/world/item/ItemStack;Z)V", at = @At("TAIL"))
    private void trueEssentials$itemChanged(ItemStack item, boolean update, CallbackInfo ci) {
        ItemFrames.itemChanged((ItemFrame) (Object) this, item);
    }
}
