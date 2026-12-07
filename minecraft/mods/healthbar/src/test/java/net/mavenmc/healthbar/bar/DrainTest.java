package net.mavenmc.healthbar.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DrainTest {
    @Test
    void trailHoldsThenShrinks() {
        Drain drain = new Drain();
        assertEquals(20.0F, drain.update(20.0F, 0));
        assertEquals(20.0F, drain.update(12.0F, 1000));
        assertEquals(20.0F, drain.update(12.0F, 1000 + Drain.HOLD_MILLIS));
        assertEquals(16.0F, drain.update(12.0F, 1000 + Drain.HOLD_MILLIS + Drain.SHRINK_MILLIS / 2), 0.01F);
        assertEquals(12.0F, drain.update(12.0F, 1000 + Drain.HOLD_MILLIS + Drain.SHRINK_MILLIS));
    }

    @Test
    void quickHitsAddUpAndHealingResets() {
        Drain drain = new Drain();
        drain.update(20.0F, 0);
        drain.update(15.0F, 100);
        assertEquals(20.0F, drain.update(10.0F, 200));
        assertEquals(18.0F, drain.update(18.0F, 5000));
    }
}
