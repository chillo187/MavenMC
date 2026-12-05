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

    @Test
    void attackTimingFollowsTheWeaponCooldown() {
        assertEquals(13, HitMath.durationTicks(12.5F, 1.0F));    // sword: attack speed 1.6
        assertEquals(15, HitMath.durationTicks(12.5F, 1.2F));
        assertEquals(2, HitMath.durationTicks(1, 1.0F), "never shorter than 2 ticks");
        assertEquals(6, HitMath.hitTick(13, 0.45F));
        assertEquals(1, HitMath.hitTick(2, 0.0F));
    }
}
