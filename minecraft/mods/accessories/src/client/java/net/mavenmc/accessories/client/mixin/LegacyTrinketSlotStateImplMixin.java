package net.mavenmc.accessories.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Mixin justification (owner decision 2026-12-06): Trinkets Updated lays out the extra slots of a slot group
 * alternately right and left of the armour slot ({@code x = (n / 2) * 18 * (-1)^n}). The vanilla tooltip of the
 * hovered armour slot opens to the right and covered the slots there. All extra slots now open to the left
 * ({@code x = -(n - 1) * 18}), so the tooltip never covers them. Trinkets offers no option or API for the direction;
 * the target is checked against the bundled 26.3 jar ({@code trinkets_version}), and {@code defaultRequire = 1} makes
 * a changed jar fail loudly at start instead of silently.
 */
@Mixin(targets = "eu.pb4.trinkets.impl.client.slot.legacy.LegacyTrinketSlotStateImpl")
public abstract class LegacyTrinketSlotStateImplMixin {
    /**
     * Replaces the sign factor {@code (-1)^n} of the horizontal slot offset. Trinkets multiplies it with
     * {@code (n / 2) * 18}; returning {@code -(n - 1) / (n / 2)} turns the product into {@code -(n - 1) * 18}.
     */
    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/lang/Math;pow(DD)D", ordinal = 0))
    private double trueAccessories$allSlotsToTheLeft(double base, double exponent) {
        return leftFactor((int) exponent);
    }

    private static double leftFactor(int n) {
        int half = n / 2;
        return half == 0 ? 1.0 : -(n - 1) / (double) half;
    }
}
