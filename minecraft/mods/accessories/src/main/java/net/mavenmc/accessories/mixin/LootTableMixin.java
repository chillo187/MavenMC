package net.mavenmc.accessories.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.mavenmc.accessories.AutoSmelt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mixin justification (Pickaxe Heater, owner decision 2026-12-08): ores mined by the wearer drop smelted. Block drops
 * come from the block's loot table with the breaking entity as parameter; Fabric's loot events only change tables
 * when they load, not per breaker. Port of Artifacts' Fabric {@code LootTableMixin} (MIT).
 */
@Mixin(LootTable.class)
public abstract class LootTableMixin {
    @ModifyReturnValue(method = "getRandomItems(Lnet/minecraft/world/level/storage/loot/LootContext;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;",
            at = @At("RETURN"))
    private ObjectArrayList<ItemStack> trueAccessories$pickaxeHeater(ObjectArrayList<ItemStack> drops, LootContext context) {
        return AutoSmelt.apply(drops, context);
    }
}
