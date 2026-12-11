package net.mavenmc.essentials.mixin;

import java.util.Optional;
import net.mavenmc.essentials.building.BuildRules;
import net.mavenmc.essentials.building.Climbing;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: upright chains are climbed like ladders (package B2) only while the server allows it; the vanilla
 * tag for climbable blocks cannot be switched at run time and would also make lying chains climbable.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Shadow
    private Optional<BlockPos> lastClimbablePos;

    @Inject(method = "onClimbable", at = @At("RETURN"), cancellable = true)
    private void trueEssentials$chains(CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (cir.getReturnValueZ() || !BuildRules.current().climbableChains() || self.isSpectator()) {
            return;
        }
        BlockPos pos = self.blockPosition();
        if (Climbing.isVerticalChain(self.level().getBlockState(pos))) {
            lastClimbablePos = Optional.of(pos);
            cir.setReturnValue(true);
        }
    }
}
