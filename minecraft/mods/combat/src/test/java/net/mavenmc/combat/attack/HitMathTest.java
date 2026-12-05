package net.mavenmc.combat.attack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.mavenmc.combat.weapon.HitShape;
import org.junit.jupiter.api.Test;

class HitMathTest {
    @Test
    void horizontalSlashHitsWideButNotBehind() {
        // Looking along +Z.
        assertTrue(HitMath.inArea(HitShape.HORIZONTAL, 50, 0, 0, 1, 0, 0, 2));
        assertTrue(HitMath.inArea(HitShape.HORIZONTAL, 50, 0, 0, 1, 1.5, 0, 2), "37° to the side");
        assertFalse(HitMath.inArea(HitShape.HORIZONTAL, 50, 0, 0, 1, 2, 0, 1), "63° to the side");
        assertFalse(HitMath.inArea(HitShape.HORIZONTAL, 50, 0, 0, 1, 0, 0, -2), "behind");
        assertFalse(HitMath.inArea(HitShape.HORIZONTAL, 50, 0, 0, 1, 0, 3, 1), "far above");
    }

    @Test
    void verticalStrikeIsNarrowSidewaysButTall() {
        assertTrue(HitMath.inArea(HitShape.VERTICAL, 50, 0, 0, 1, 0, 1.5, 2), "above in front");
        assertFalse(HitMath.inArea(HitShape.VERTICAL, 50, 0, 0, 1, 1.5, 0, 2), "37° to the side");
    }

    @Test
    void thrustIsANarrowCone() {
        assertTrue(HitMath.inArea(HitShape.THRUST, 30, 0, 0, 1, 0.5, 0.2, 2));
        assertFalse(HitMath.inArea(HitShape.THRUST, 30, 0, 0, 1, 1.5, 0, 1.5));
    }
}
