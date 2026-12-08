package net.mavenmc.healthbar.numbers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.mavenmc.healthbar.config.HealthBarConfig;
import org.junit.jupiter.api.Test;

class NumberFilterTest {
    private static final HealthBarConfig D = HealthBarConfig.DEFAULTS;

    @Test
    void defaultsShowOnlyOwnHits() {
        assertTrue(NumberFilter.showsDamage(D, NumberFilter.Source.OWN));
        assertFalse(NumberFilter.showsDamage(D, NumberFilter.Source.OTHER));
        assertFalse(NumberFilter.showsDamage(D, NumberFilter.Source.TAKEN));
        assertFalse(NumberFilter.showsHealing(D, true));
        assertFalse(NumberFilter.showsHealing(D, false));
    }

    @Test
    void switchesAndMasterSwitch() {
        HealthBarConfig all = D.with(b -> {
            b.numbersOthers = true;
            b.playerDamage = true;
            b.healingOthers = true;
        });
        assertTrue(NumberFilter.showsDamage(all, NumberFilter.Source.OTHER));
        assertTrue(NumberFilter.showsDamage(all, NumberFilter.Source.TAKEN));
        assertTrue(NumberFilter.showsHealing(all, false));
        assertFalse(NumberFilter.showsHealing(all, true));
        HealthBarConfig off = all.with(b -> b.damageNumbers = false);
        assertFalse(NumberFilter.showsDamage(off, NumberFilter.Source.OWN));
        assertFalse(NumberFilter.showsHealing(off, false));
    }

    @Test
    void ownMeleeNeedsARecentAttackAndCloseRange() {
        assertTrue(NumberFilter.ownMelee(5, 3.0));
        assertFalse(NumberFilter.ownMelee(NumberFilter.ATTACK_TICKS + 1, 3.0));
        assertFalse(NumberFilter.ownMelee(5, 12.0));
    }

    @Test
    void resetsTouchOnlyTheirTab() {
        HealthBarConfig changed = D.with(b -> {
            b.scale = 200;
            b.numberScale = 200;
        });
        assertEquals(200, changed.resetBars().numberScale());
        assertEquals(100, changed.resetBars().scale());
        assertEquals(200, changed.resetNumbers().scale());
        assertEquals(100, changed.resetNumbers().numberScale());
    }
}
