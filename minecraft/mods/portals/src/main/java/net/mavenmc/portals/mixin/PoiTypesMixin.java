package net.mavenmc.portals.mixin;

import java.util.Optional;
import net.mavenmc.portals.lying.LyingPortals;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lying portals as points of interest, so the portal search finds them. Vanilla fills its state-to-type map only for
 * its own types during bootstrap, before mods register theirs; Custom Nether Portals solves it the same way.
 */
@Mixin(PoiTypes.class)
public abstract class PoiTypesMixin {
    @Inject(method = "forState", at = @At("HEAD"), cancellable = true)
    private static void truePortals$lyingPortalType(BlockState state, CallbackInfoReturnable<Optional<Holder<PoiType>>> cir) {
        if (LyingPortals.is(state)) {
            cir.setReturnValue(Optional.of(LyingPortals.poiHolder()));
        }
    }

    @Inject(method = "hasPoi", at = @At("HEAD"), cancellable = true)
    private static void truePortals$lyingPortalHasPoi(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (LyingPortals.is(state)) {
            cir.setReturnValue(true);
        }
    }
}
