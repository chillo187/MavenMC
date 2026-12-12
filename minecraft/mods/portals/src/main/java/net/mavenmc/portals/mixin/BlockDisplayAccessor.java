package net.mavenmc.portals.mixin;

import net.minecraft.world.entity.Display;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Block of a blueprint hologram's block display (private setter in 26.3, see {@link DisplayAccessor}). */
@Mixin(Display.BlockDisplay.class)
public interface BlockDisplayAccessor {
    @Invoker("setBlockState")
    void truePortals$setBlockState(BlockState state);
}
