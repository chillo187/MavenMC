package net.mavenmc.healthbar.bar;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.mavenmc.healthbar.config.HealthBarConfig;
import org.junit.jupiter.api.Test;

class VisibilityTest {
    private static final HealthBarConfig D = HealthBarConfig.DEFAULTS;

    private static Visibility.Facts facts(Visibility.Group group, boolean hovered, boolean damaged, boolean aggressive) {
        return new Visibility.Facts(group, true, true, hovered, damaged, aggressive, false);
    }

    @Test
    void defaultsShowLookedAtAndHurtMobsOnly() {
        assertTrue(Visibility.shows(D, facts(Visibility.Group.HOSTILE, true, false, false)));
        assertTrue(Visibility.shows(D, facts(Visibility.Group.PASSIVE, false, true, false)));
        assertFalse(Visibility.shows(D, facts(Visibility.Group.HOSTILE, false, false, true)));
        assertFalse(Visibility.shows(D, facts(Visibility.Group.PLAYER, true, true, true)));
        assertTrue(Visibility.shows(D, facts(Visibility.Group.PET, true, false, false)));
    }

    @Test
    void neverThroughWallsOrOutOfRange() {
        HealthBarConfig always = D.with(b -> b.showAlways = true);
        assertFalse(Visibility.shows(always, new Visibility.Facts(Visibility.Group.HOSTILE, true, false, true, true, true, false)));
        assertFalse(Visibility.shows(always, new Visibility.Facts(Visibility.Group.HOSTILE, false, true, true, true, true, false)));
        assertFalse(Visibility.shows(always, new Visibility.Facts(Visibility.Group.HOSTILE, true, true, true, true, true, true)));
        assertTrue(Visibility.shows(always, facts(Visibility.Group.HOSTILE, false, false, false)));
    }

    @Test
    void aggressiveSwitch() {
        HealthBarConfig aggro = D.with(b -> {
            b.showHovered = false;
            b.showDamaged = false;
            b.showAggressive = true;
        });
        assertTrue(Visibility.shows(aggro, facts(Visibility.Group.HOSTILE, false, false, true)));
        assertFalse(Visibility.shows(aggro, facts(Visibility.Group.HOSTILE, true, true, false)));
    }

    @Test
    void offMeansNothing() {
        assertFalse(Visibility.shows(D.with(b -> b.enabled = false), facts(Visibility.Group.HOSTILE, true, true, true)));
    }
}
