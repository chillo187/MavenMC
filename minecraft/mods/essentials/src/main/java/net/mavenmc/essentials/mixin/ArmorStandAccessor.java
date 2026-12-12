package net.mavenmc.essentials.mixin;

import net.minecraft.world.entity.decoration.ArmorStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Mixin justification: the armor stand inventory (package B4) must not open on stands whose slots a map maker locked
 * ({@code DisabledSlots}); vanilla keeps that private and has no getter.
 */
@Mixin(ArmorStand.class)
public interface ArmorStandAccessor {
    @Accessor("disabledSlots")
    int trueEssentials$disabledSlots();
}
