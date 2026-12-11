package net.mavenmc.essentials.mixin;

import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Mixin justification: exhaustion is private and never sent to the client; package G1 shows it like AppleSkin. */
@Mixin(FoodData.class)
public interface FoodDataAccessor {
    @Accessor("exhaustionLevel")
    float trueEssentials$exhaustion();
}
