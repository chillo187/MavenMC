package net.mavenmc.enchanting.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.BiConsumer;
import net.mavenmc.enchanting.TrueEnchanting;
import net.mavenmc.enchanting.table.TableItems;
import net.mavenmc.enchanting.table.TableItemsHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Items stay in the enchanting table (spec 3.2, after Easy Magic): on the server, the menu works directly on the
 * slots kept by the table instead of its own temporary container, and closing the menu no longer hands the item
 * and lapis back. Why a mixin: the container is created and emptied inside the menu's constructor and
 * {@code removed}; Fabric API offers no hook there.
 */
@Mixin(EnchantmentMenu.class)
abstract class EnchantmentMenuMixin {
    @Shadow
    @Final
    @Mutable
    private Container enchantSlots;

    @Redirect(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/inventory/EnchantmentMenu;enchantSlots:Lnet/minecraft/world/Container;",
                    opcode = org.objectweb.asm.Opcodes.PUTFIELD))
    private void trueEnchanting$useTableSlots(EnchantmentMenu menu, Container vanilla, int id, Inventory inventory, ContainerLevelAccess access) {
        Container slots = vanilla;
        if (TrueEnchanting.config().itemsStay()) {
            TableItems kept = access.evaluate((Level level, BlockPos pos) ->
                    level.getBlockEntity(pos) instanceof TableItemsHolder holder ? holder.trueEnchanting$items() : null).orElse(null);
            if (kept != null) {
                kept.open(menu);
                slots = kept;
            }
        }
        this.enchantSlots = slots;
    }

    /** A table that kept an item shows its offers right away (vanilla only computes them when a slot changes). */
    @Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V", at = @At("TAIL"))
    private void trueEnchanting$offersForKeptItem(int id, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
        if (this.enchantSlots instanceof TableItems kept && !kept.isEmpty()) {
            ((EnchantmentMenu) (Object) this).slotsChanged(kept);
        }
    }

    @WrapOperation(method = "removed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/ContainerLevelAccess;execute(Ljava/util/function/BiConsumer;)V"))
    private void trueEnchanting$keepItems(ContainerLevelAccess access, BiConsumer<Level, BlockPos> giveBack, Operation<Void> original) {
        if (this.enchantSlots instanceof TableItems kept) {
            kept.close((EnchantmentMenu) (Object) this);
            return;
        }
        original.call(access, giveBack);
    }
}
