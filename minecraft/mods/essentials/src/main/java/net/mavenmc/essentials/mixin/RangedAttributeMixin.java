package net.mavenmc.essentials.mixin;

import net.mavenmc.essentials.building.BuildRules;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin justification: the armor value is capped at 30 by its attribute (package G2 raises it to 40, owner decision
 * 2026-12-10), while the server allows it. Attribute limits are fixed at registration; Fabric API cannot change them.
 */
@Mixin(RangedAttribute.class)
public abstract class RangedAttributeMixin {
    /** The raised armor limit. */
    private static final double ARMOR_LIMIT = 40.0;

    @Inject(method = "sanitizeValue", at = @At("RETURN"), cancellable = true)
    private void trueEssentials$armorLimit(double value, CallbackInfoReturnable<Double> cir) {
        if ((Object) this == Attributes.ARMOR.value() && BuildRules.current().armorLimit40() && !Double.isNaN(value)) {
            cir.setReturnValue(Math.max(0.0, Math.min(ARMOR_LIMIT, value)));
        }
    }
}
