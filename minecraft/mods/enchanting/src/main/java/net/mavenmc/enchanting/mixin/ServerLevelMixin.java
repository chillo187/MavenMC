package net.mavenmc.enchanting.mixin;

import net.mavenmc.enchanting.effect.EffectMath;
import net.mavenmc.enchanting.effect.TrueEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Featherstep (spec 3.5 #15): a footstep of an entity wearing Featherstep boots sometimes causes no vibration
 * (25 % per level), so sculk sensors and the Warden notice it less. Only the step event is touched. Why a
 * mixin: every game event ends in this method; Fabric API has no game event hook (same place as Enchantments
 * Reforged).
 */
@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    @Inject(method = "gameEvent(Lnet/minecraft/core/Holder;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/gameevent/GameEvent$Context;)V",
            at = @At("HEAD"), cancellable = true)
    private void trueEnchanting$featherstep(Holder<GameEvent> event, Vec3 position, GameEvent.Context context, CallbackInfo ci) {
        if (!event.is(GameEvent.STEP) || !(context.sourceEntity() instanceof LivingEntity walker)) {
            return;
        }
        int level = TrueEnchantments.level(walker.getItemBySlot(EquipmentSlot.FEET), TrueEnchantments.FEATHERSTEP);
        if (level > 0 && walker.getRandom().nextFloat() < EffectMath.FEATHERSTEP_CHANCE_PER_LEVEL * level) {
            ci.cancel();
        }
    }
}
