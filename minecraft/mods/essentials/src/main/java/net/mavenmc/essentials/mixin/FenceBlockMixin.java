package net.mavenmc.essentials.mixin;

import net.mavenmc.essentials.building.Connections;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mixin justification: which neighbours a vanilla fence joins (package B3); Fabric API has no hook for it. */
@Mixin(FenceBlock.class)
public abstract class FenceBlockMixin {
    @Inject(method = "connectsTo", at = @At("RETURN"), cancellable = true)
    private void trueEssentials$connect(BlockState other, boolean sturdy, Direction direction, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && Connections.fenceJoins(other)) {
            cir.setReturnValue(true);
        }
    }
}
