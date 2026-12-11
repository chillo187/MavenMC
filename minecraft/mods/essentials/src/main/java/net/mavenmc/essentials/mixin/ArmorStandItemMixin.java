package net.mavenmc.essentials.mixin;

import net.mavenmc.essentials.building.ArmorStands;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ArmorStandItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Mixin justification: only stands placed from the item get arms (package B4), stands that already exist keep theirs.
 * Fabric API's entity load event cannot tell a new stand from one loaded with the world.
 */
@Mixin(ArmorStandItem.class)
public abstract class ArmorStandItemMixin {
    @ModifyArg(method = "useOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;addFreshEntityWithPassengers(Lnet/minecraft/world/entity/Entity;)V"))
    private Entity trueEssentials$arms(Entity entity) {
        if (entity instanceof ArmorStand stand) {
            ArmorStands.placed(stand);
        }
        return entity;
    }
}
