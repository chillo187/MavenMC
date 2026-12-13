package net.mavenmc.enchanting.mixin;

import net.mavenmc.enchanting.effect.TrueEnchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Curse of Irreparability (spec 3.5 #22): at the anvil an item with this curse cannot be repaired – neither
 * with material nor with a second item. Renaming alone and adding enchanted books still work. Why a mixin: the
 * anvil result is computed in vanilla menu code; Fabric API has no anvil hook.
 */
@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin extends ItemCombinerMenu {
    @Shadow
    @Final
    private DataSlot cost;

    private AnvilMenuMixin() {
        super(null, 0, null, null, null);
    }

    @Inject(method = "createResult", at = @At("TAIL"))
    private void trueEnchanting$irreparable(CallbackInfo ci) {
        ItemStack item = this.inputSlots.getItem(0);
        ItemStack other = this.inputSlots.getItem(1);
        if (!other.isEmpty() && !other.has(DataComponents.STORED_ENCHANTMENTS)
                && TrueEnchantments.level(item, TrueEnchantments.IRREPARABILITY) > 0) {
            this.resultSlots.setItem(0, ItemStack.EMPTY);
            this.cost.set(0);
        }
    }
}
