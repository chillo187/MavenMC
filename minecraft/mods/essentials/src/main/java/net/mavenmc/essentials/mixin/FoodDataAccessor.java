package net.mavenmc.essentials.mixin;

import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Mixin justification: exhaustion is private and never sent to the client; the food values (package G1, port of
 * AppleSkin) read it on the server and set the synced value on the client.
 */
@Mixin(FoodData.class)
public interface FoodDataAccessor {
    @Accessor("exhaustionLevel")
    float trueEssentials$exhaustion();

    @Accessor("exhaustionLevel")
    void trueEssentials$setExhaustion(float exhaustion);
}
