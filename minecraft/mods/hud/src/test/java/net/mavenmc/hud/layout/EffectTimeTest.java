package net.mavenmc.hud.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EffectTimeTest {
    @Test
    void formatsMinutesHoursAndInfinite() {
        assertEquals("0:00", EffectTime.format(0, false));
        assertEquals("0:09", EffectTime.format(199, false));
        assertEquals("1:30", EffectTime.format(1800, false));
        assertEquals("8:00", EffectTime.format(9600, false));
        assertEquals("1:00:05", EffectTime.format(72100, false));
        assertEquals("∞", EffectTime.format(-1, true));
        assertEquals("0:00", EffectTime.format(-5, false));
    }
}
