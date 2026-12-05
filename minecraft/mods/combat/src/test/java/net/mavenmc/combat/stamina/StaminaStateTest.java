package net.mavenmc.combat.stamina;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StaminaStateTest {
    @Test
    void consumingWaitsBeforeRegenerating() {
        StaminaState state = new StaminaState(15.0F);
        assertTrue(state.tryConsume(4.0F));
        assertEquals(11.0F, state.stamina(), 1.0E-6);
        assertFalse(new StaminaState(3.0F).tryConsume(4.0F), "not enough left");
        for (int tick = 0; tick < StaminaState.REGEN_AWAIT_TICKS - 1; tick++) {
            state.tick(15.0F, 1.0F, false);
        }
        assertEquals(11.0F, state.stamina(), 1.0E-6, "no regeneration during the wait (Epic Fight: 30 ticks)");
        state.tick(15.0F, 1.0F, false);
        assertTrue(state.stamina() > 11.0F, "regenerates after the wait");
    }

    @Test
    void attacksPauseTheWait() {
        StaminaState state = new StaminaState(5.0F);
        state.action();
        for (int tick = 0; tick < 100; tick++) {
            state.tick(15.0F, 1.0F, true);
        }
        assertEquals(5.0F, state.stamina(), 1.0E-6, "no regeneration while attacking");
    }

    @Test
    void fullRegenerationTakesSomeSeconds() {
        StaminaState state = new StaminaState(0.0F);
        int ticks = 0;
        while (state.stamina() < 15.0F && ticks < 1000) {
            state.tick(15.0F, 1.0F, false);
            ticks++;
        }
        assertTrue(ticks > 40 && ticks < 120, "empty to full in " + ticks + " ticks");
    }

    @Test
    void heavyArmorCostsMore() {
        assertEquals(1.0F, StaminaState.costFactor(0, 1.0F), 1.0E-6, "no armor");
        assertEquals(2.25F, StaminaState.costFactor(20, 1.0F), 1.0E-6, "full diamond armor (Epic Fight weight 90 / 40)");
        assertEquals(1.0F, StaminaState.costFactor(20, 0.0F), 1.0E-6, "penalty off");
    }
}
