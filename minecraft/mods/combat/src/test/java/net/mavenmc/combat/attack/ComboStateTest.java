package net.mavenmc.combat.attack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ComboStateTest {
    @Test
    void tapsRunThroughTheComboAndWrapAround() {
        ComboState combo = new ComboState();
        assertEquals(0, combo.next(100, 3, 10));
        combo.start(0, 100, 12, 5);
        assertEquals(-1, combo.next(105, 3, 10), "attack still running");
        assertEquals(1, combo.next(110, 3, 10), "buffered tap near the end continues the combo");
        combo.start(1, 110, 12, 5);
        assertEquals(112, combo.start(), "buffered attack starts when the previous ends");
        assertEquals(2, combo.next(122, 3, 10));
        combo.start(2, 122, 12, 5);
        assertEquals(0, combo.next(148, 3, 10), "after the last attack the combo starts again");
    }

    @Test
    void pauseLongerThanTheWindowRestartsTheCombo() {
        ComboState combo = new ComboState();
        combo.start(0, 0, 10, 4);
        assertEquals(0, combo.next(25, 3, 10));
    }

    @Test
    void hitHappensOnceAtTheHitTick() {
        ComboState combo = new ComboState();
        combo.start(0, 50, 10, 4);
        assertFalse(combo.takeHit(53));
        assertTrue(combo.takeHit(54));
        assertFalse(combo.takeHit(55));
        assertTrue(combo.isAttacking(59));
        assertFalse(combo.isAttacking(60));
    }

    @Test
    void anOlderClockForgetsTheAttack() {
        ComboState state = new ComboState();
        state.start(0, 5000, 20, 8);
        assertTrue(state.isAttacking(5005));
        // Another world with an earlier game time: nothing is running there.
        assertFalse(state.isAttacking(100), "attack of the old world is forgotten");
        assertEquals(0, state.next(100, 3, 10), "a new combo starts at once");
    }
}
