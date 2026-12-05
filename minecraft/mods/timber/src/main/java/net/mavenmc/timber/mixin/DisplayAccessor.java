package net.mavenmc.timber.mixin;

import com.mojang.math.Transformation;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Access to the private transformation setters of display entities for the falling-tree animation (spec T8).
 *
 * <p>Mixin justification: vanilla only sets these through NBT/commands; Fabric API has no display-entity API.
 * The invokers call the vanilla setters unchanged.
 */
@Mixin(Display.class)
public interface DisplayAccessor {
    @Invoker("setTransformation")
    void trueTimber$setTransformation(Transformation transformation);

    @Invoker("setTransformationInterpolationDuration")
    void trueTimber$setTransformationInterpolationDuration(int ticks);

    @Invoker("setTransformationInterpolationDelay")
    void trueTimber$setTransformationInterpolationDelay(int ticks);
}
