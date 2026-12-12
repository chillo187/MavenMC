package net.mavenmc.enchanting.mixin;

import java.util.Optional;
import net.mavenmc.enchanting.grind.Disenchanting;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Taking a disenchanting result (spec 3.3): the source keeps its item, one book is used, levels are charged,
 * and the result can only be taken when the player can pay. Why a mixin: the result slot is an anonymous class
 * of the grindstone menu whose {@code onTake} clears both inputs and gives experience back.
 */
@Mixin(targets = "net.minecraft.world.inventory.GrindstoneMenu$4")
abstract class GrindstoneResultSlotMixin extends Slot {
    @Shadow
    @Final
    GrindstoneMenu this$0;

    private GrindstoneResultSlotMixin(Container container, int slot, int x, int y) {
        super(container, slot, x, y);
    }

    @Override
    public boolean mayPickup(Player player) {
        Optional<Disenchanting.Plan> plan = trueEnchanting$plan();
        if (plan.isPresent() && !Disenchanting.affordable(plan.get(), player)) {
            return false;
        }
        return super.mayPickup(player);
    }

    @Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
    private void trueEnchanting$disenchant(Player player, ItemStack taken, CallbackInfo ci) {
        Optional<Disenchanting.Plan> plan = trueEnchanting$plan();
        if (plan.isEmpty()) {
            return;
        }
        Disenchanting.apply(plan.get(), ((GrindstoneMenuAccessor) this$0).trueEnchanting$repairSlots(), player);
        player.level().playSound(null, player.blockPosition(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 1.0f, 1.0f);
        ci.cancel();
    }

    @Unique
    private Optional<Disenchanting.Plan> trueEnchanting$plan() {
        Container inputs = ((GrindstoneMenuAccessor) this$0).trueEnchanting$repairSlots();
        return Disenchanting.plan(inputs.getItem(0), inputs.getItem(1));
    }
}
