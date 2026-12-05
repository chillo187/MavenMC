package net.mavenmc.timber.mixin;

import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Access to the private block-state setter of block display entities (falling-tree animation, spec T8).
 *
 * <p>Mixin justification: see {@link DisplayAccessor}.
 */
@Mixin(Display.BlockDisplay.class)
public interface BlockDisplayAccessor {
    @Invoker("setBlockState")
    void trueTimber$setBlockState(BlockState state);
}
