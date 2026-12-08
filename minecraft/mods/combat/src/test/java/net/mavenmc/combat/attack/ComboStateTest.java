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
        combo.start(0, 100, 12);
        assertEquals(-1, combo.next(105, 3, 10), "attack still running");
        assertEquals(1, combo.next(110, 3, 10), "buffered tap near the end continues the combo");
        combo.start(1, 110, 12);
        assertEquals(112, combo.start(), "buffered attack starts when the previous ends");
        assertEquals(2, combo.next(122, 3, 10));
        combo.start(2, 122, 12);
        assertEquals(0, combo.next(148, 3, 10), "after the last attack the combo starts again");
    }

    @Test
    void pauseLongerThanTheWindowRestartsTheCombo() {
        ComboState combo = new ComboState();
        combo.start(0, 0, 10);
        assertEquals(0, combo.next(25, 3, 10));
    }

    @Test
    void attackLastsItsLength() {
        ComboState combo = new ComboState();
        combo.start(0, 50, 10);
        assertTrue(combo.isAttacking(59));
        assertFalse(combo.isAttacking(60));
        assertFalse(combo.ready(56));
        assertTrue(combo.ready(57), "buffer before the end");
    }

    @Test
    void dashAndAirAttacksKeepTheComboPosition() {
        ComboState combo = new ComboState();
        combo.start(0, 0, 10);
        combo.startSpecial(10, 12);
        assertEquals(0, combo.index(), "a dash does not advance the combo");
        assertTrue(combo.isAttacking(21));
        assertEquals(1, combo.next(22, 3, 10), "the combo continues after the dash");
    }

    @Test
    void anOlderClockForgetsTheAttack() {
        ComboState state = new ComboState();
        state.start(0, 5000, 20);
        assertTrue(state.isAttacking(5005));
        // Another world with an earlier game time: nothing is running there.
        assertFalse(state.isAttacking(100), "attack of the old world is forgotten");
        assertEquals(0, state.next(100, 3, 10), "a new combo starts at once");
    }

    @Test
    void aBufferedAttackIsKept() {
        ComboState state = new ComboState();
        state.start(0, 100, 10);
        assertEquals(1, state.next(108, 3, 10), "tap in the buffer: second attack");
        state.start(1, 108, 10); // starts at 110, two ticks in the future
        assertTrue(state.isAttacking(109));
        assertEquals(1, state.index(), "the buffered attack is not forgotten (spamming restarted the combo)");
        assertEquals(-1, state.next(109, 3, 10), "spam during the buffered attack is ignored");
    }

    @Test
    void theServerAcceptsATapTheClientAcceptedALittleEarlier() {
        ComboState client = new ComboState();
        ComboState server = new ComboState(ComboState.BUFFER_TICKS + ComboState.SERVER_EXTRA_TICKS);
        client.start(0, 100, 10);
        server.start(0, 101, 10); // the click packet arrived a tick later
        long tap = 107; // the client accepts it (3 ticks before its end at 110)
        org.junit.jupiter.api.Assertions.assertEquals(1, client.next(tap, 5, 10));
        org.junit.jupiter.api.Assertions.assertEquals(1, server.next(tap, 5, 10), "the server follows the client");
    }
}
