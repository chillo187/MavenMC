package net.mavenmc.portals.mixin;

import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Portal name tags (TP8c) and blueprint holograms (TP8g) are vanilla display entities, so every client draws them without own rendering code.
 * Their setters are private in 26.3 (vanilla only sets them from commands/NBT); this accessor calls them directly
 * instead of building NBT.
 */
@Mixin(Display.class)
public interface DisplayAccessor {
    @Invoker("setBillboardConstraints")
    void truePortals$setBillboard(Display.BillboardConstraints constraints);

    @Invoker("setViewRange")
    void truePortals$setViewRange(float range);

    @Invoker("setTransformation")
    void truePortals$setTransformation(com.mojang.math.Transformation transformation);
}
