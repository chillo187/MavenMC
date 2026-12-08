package net.mavenmc.combat.attack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StunAndTraceTest {
    @Test
    void stunGrowsWithImpact() {
        assertEquals(0.24F, new Stun().hit(0.9F, 0.0), 1.0E-4, "iron sword: (0.25 + 0.09) - 0.1 s");
        assertEquals(0.51F, new Stun().hit(3.6F, 0.0), 1.0E-4, "iron greatsword");
        assertEquals(Stun.LONG, new Stun().hit(6.0F, 0.0), 1.0E-4, "long stun cap");
        assertEquals(0.12F, new Stun().hit(0.9F, 0.5), 1.0E-4, "knockback resistance halves it");
    }

    @Test
    void hitsInQuickSuccessionStunLess() {
        Stun stun = new Stun();
        float first = stun.hit(2.0F, 0.0);
        float second = stun.hit(2.0F, 0.0);
        assertTrue(second < first, "the stun reduction builds up");
        for (int tick = 0; tick < 40; tick++) {
            stun.tick();
        }
        assertEquals(0.0F, stun.reduction(), 1.0E-6, "after a pause it is gone");
        assertEquals(first, stun.hit(2.0F, 0.0), 1.0E-4);
        assertTrue(!stun.idle());
    }

    @Test
    void stepStopsInReachOfTheTarget() {
        // Facing +Z (yaw 0), target 2 blocks ahead, both 0.6 wide: stop radius 0.84 → 1.16 of a 1.5-block step.
        float scale = RootTrace.scale(0, 0, 0.0F, 0, 2.0, 1.2F, 0.0F, 1.5);
        assertEquals(1.16 / 1.5, scale, 1.0E-4);
        assertEquals(0.0F, RootTrace.scale(0, 0, 0.0F, 0, 0.7, 1.2F, 0.0F, 1.5), 1.0E-6, "already in reach: no step");
        assertEquals(1.0F, RootTrace.scale(0, 0, 0.0F, 0, 10.0, 1.2F, 0.0F, 1.5), 1.0E-6, "far away: the full step");
        assertEquals(1.0F, RootTrace.scale(0, 0, 0.0F, 2.0, 0.0, 1.2F, 0.0F, 1.5), 1.0E-6, "target to the side: no change");
        assertEquals(0.0F, RootTrace.scale(0, 0, 0.0F, 0, 1.8, 1.2F, 1.0F, 1.5), 1.0E-6, "greatsword: stops 1 block earlier");
    }

    @Test
    void onlyForwardAndSidewaysShrink() {
        double[] scaled = RootTrace.apply(new double[]{0.4, 0.1, 1.0}, 0.5F);
        assertEquals(0.2, scaled[0], 1.0E-9);
        assertEquals(0.1, scaled[1], 1.0E-9);
        assertEquals(0.5, scaled[2], 1.0E-9);
        assertEquals(-0.3, RootTrace.apply(new double[]{0, 0, -0.3}, 0.5F)[2], 1.0E-9, "backwards steps stay");
    }
}
