package net.mavenmc.healthbar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DamageColorsTest {
    private static final int SM = 0xFFAA00;
    private static final int MD = 0xFF0000;
    private static final int LG = 0xAA0000;

    @Test
    void parsesHexWithAndWithoutHash() {
        assertEquals(0xFFAA00, DamageColors.parse("#ffaa00"));
        assertEquals(0x123456, DamageColors.parse(" 123456 "));
        assertEquals(-1, DamageColors.parse("#12345"));
        assertEquals(-1, DamageColors.parse("#GG0000"));
    }

    @Test
    void colourByHitSize() {
        assertEquals(0xFF000000 | SM, DamageColors.forDamage(1.0F, SM, MD, LG));
        assertEquals(0xFF000000 | MD, DamageColors.forDamage(8.0F, SM, MD, LG));
        assertEquals(0xFF000000 | LG, DamageColors.forDamage(20.0F, SM, MD, LG));
        assertEquals(0xFF000000 | 0xFF5500, DamageColors.forDamage(5.0F, SM, MD, LG));
    }

    @Test
    void invalidColourKeepsDefault() {
        HealthBarConfig c = HealthBarConfig.DEFAULTS.with(b -> b.colorSmall = "red");
        assertEquals("#FFAA00", c.colorSmall());
        assertEquals("#00FF00", HealthBarConfig.DEFAULTS.with(b -> b.colorLarge = "#00ff00").colorLarge());
    }
}
