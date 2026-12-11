package net.mavenmc.essentials.mixin;

import net.mavenmc.essentials.building.Connections;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Mixin justification: glass panes and bars join fences too (package B3); Fabric API has no hook for it. */
@Mixin(IronBarsBlock.class)
public abstract class IronBarsBlockMixin {
    @Inject(method = "attachsTo", at = @At("RETURN"), cancellable = true)
    private void trueEssentials$connect(BlockState other, boolean sturdy, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValueZ() && Connections.joinsFence(other)) {
            cir.setReturnValue(true);
        }
    }
}
