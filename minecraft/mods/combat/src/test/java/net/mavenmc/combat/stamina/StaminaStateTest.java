package net.mavenmc.combat.stamina;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StaminaStateTest {
    @Test
    void refillWaitsOneSecondAfterSpending() {
        StaminaState state = new StaminaState(25.0F);
        assertTrue(state.tryConsume(10.0F));
        assertEquals(15.0F, state.stamina(), 1.0E-6);
        for (int tick = 0; tick < StaminaState.REGEN_DELAY_TICKS; tick++) {
            state.tick(25.0F, 1.0F);
        }
        assertEquals(15.0F, state.stamina(), 1.0E-6, "no refill during the second after spending");
        state.tick(25.0F, 1.0F);
        assertEquals(15.25F, state.stamina(), 1.0E-6, "then 5 points per second");
    }

    @Test
    void refillsWithoutSpending() {
        StaminaState state = new StaminaState(10.0F);
        for (int tick = 0; tick < 20; tick++) {
            state.tick(25.0F, 1.0F);
        }
        assertEquals(15.0F, state.stamina(), 1.0E-4, "nothing paused it: 5 points in one second");
    }

    @Test
    void startingWheelRefillsInFiveSeconds() {
        StaminaState state = new StaminaState(0.0F);
        int ticks = 0;
        while (state.stamina() < 25.0F && ticks < 1000) {
            state.tick(25.0F, 1.0F);
            ticks++;
        }
        assertEquals(100, ticks, "25 points at 5 per second");
    }

    @Test
    void emptyWheelExhaustsUntilAQuarterIsBack() {
        StaminaState state = new StaminaState(10.0F);
        assertTrue(state.tryConsume(10.0F), "the last points can be spent");
        assertTrue(state.exhausted());
        for (int tick = 0; tick < StaminaState.REGEN_DELAY_TICKS + 20; tick++) {
            state.tick(40.0F, 1.0F);
        }
        assertEquals(5.0F, state.stamina(), 1.0E-4);
        assertFalse(state.tryConsume(1.0F), "exhausted: nothing that costs stamina works");
        for (int tick = 0; tick < StaminaState.REGEN_DELAY_TICKS + 40; tick++) {
            state.tick(40.0F, 1.0F);
        }
        assertFalse(state.exhausted(), "a quarter of the own wheel (10 of 40) is back");
        assertTrue(state.tryConsume(1.0F));
    }

    @Test
    void actionNeedsItsFullCost() {
        StaminaState state = new StaminaState(5.0F);
        assertFalse(state.tryConsume(10.0F), "5 points are not enough for a roll of 10");
        assertEquals(5.0F, state.stamina(), 1.0E-6, "nothing taken");
        assertFalse(state.exhausted());
    }

    @Test
    void fullWheelGivesTenRolls() {
        StaminaState state = new StaminaState(100.0F);
        int rolls = 0;
        while (state.tryConsume(10.0F)) {
            rolls++;
        }
        assertEquals(10, rolls);
        assertTrue(state.exhausted(), "the tenth roll emptied the wheel");
    }

    @Test
    void smallerWheelCapsTheStamina() {
        StaminaState state = new StaminaState(50.0F);
        state.tick(25.0F, 1.0F);
        assertEquals(25.0F, state.stamina(), 1.0E-6, "a bonus item was taken off");
    }

    @Test
    void heavyArmorCostsMore() {
        assertEquals(1.0F, StaminaState.costFactor(0, 1.0F), 1.0E-6, "no armor");
        assertEquals(2.25F, StaminaState.costFactor(20, 1.0F), 1.0E-6, "full diamond armor (weight 90 / 40)");
        assertEquals(1.0F, StaminaState.costFactor(20, 0.0F), 1.0E-6, "penalty off");
    }
}
