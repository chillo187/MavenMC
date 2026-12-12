package net.mavenmc.portals.mixin;

import net.mavenmc.portals.design.Blueprints;
import net.mavenmc.portals.shape.FreeShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Free shapes and blueprints (TP8g): fire placed inside a closed frame of any form, or inside a finished blueprint,
 * opens a nether portal. Vanilla does the same for obsidian
 * rectangles in this method; Fabric API has no event for it. Hooking fire placement covers every way fire appears
 * (flint and steel, fire charge, dispensers, spreading fire), as Custom Portal API does for its fire-lit portals.
 */
@Mixin(BaseFireBlock.class)
public abstract class BaseFireBlockMixin {
    @Inject(method = "onPlace", at = @At("HEAD"), cancellable = true)
    private void truePortals$openFreeShape(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston,
                                           CallbackInfo ci) {
        if (!level.isClientSide() && !oldState.is(state.getBlock()) && (Blueprints.tryIgnite(level, pos) || FreeShapes.tryOpen(level, pos))) {
            ci.cancel();
        }
    }
}
