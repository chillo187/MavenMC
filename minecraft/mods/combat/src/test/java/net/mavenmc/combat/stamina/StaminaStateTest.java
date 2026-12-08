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
    void emptyWheelExhaustsUntilOneArrowIsBack() {
        StaminaState state = new StaminaState(StaminaState.ROLL_COST);
        assertTrue(state.tryConsume(StaminaState.ROLL_COST), "the last points can be spent");
        assertTrue(state.exhausted());
        for (int tick = 0; tick < StaminaState.REGEN_DELAY_TICKS + 60; tick++) {
            state.tick(40.0F, 1.0F);
        }
        assertEquals(15.0F, state.stamina(), 1.0E-4);
        assertFalse(state.tryConsume(1.0F), "exhausted: nothing that costs stamina works");
        for (int tick = 0; tick < StaminaState.REGEN_DELAY_TICKS + 19; tick++) {
            state.tick(40.0F, 1.0F); // the attempt paused the refill again
        }
        assertTrue(state.exhausted(), "19.75 points: one arrow is not back yet");
        state.tick(40.0F, 1.0F);
        assertFalse(state.exhausted(), "one arrow (20 points) is back");
        assertTrue(state.tryConsume(StaminaState.ROLL_COST));
    }

    @Test
    void actionNeedsItsFullCost() {
        StaminaState state = new StaminaState(15.0F);
        assertFalse(state.tryConsume(StaminaState.ROLL_COST), "15 points are not enough for a roll of 20");
        assertEquals(15.0F, state.stamina(), 1.0E-6, "nothing taken");
        assertFalse(state.exhausted());
        assertTrue(state.tryConsume(StaminaState.BLOCK_COST), "a block costs 10");
    }

    @Test
    void fullWheelGivesFiveRolls() {
        StaminaState state = new StaminaState(StaminaState.WHEEL);
        int rolls = 0;
        while (state.tryConsume(StaminaState.ROLL_COST)) {
            rolls++;
        }
        assertEquals(5, rolls, "one arrow per roll, five arrows on a full wheel");
        assertTrue(state.exhausted(), "the fifth roll emptied the wheel");
    }

    @Test
    void smallerWheelCapsTheStamina() {
        StaminaState state = new StaminaState(50.0F);
        state.tick(25.0F, 1.0F);
        assertEquals(25.0F, state.stamina(), 1.0E-6, "a bonus item was taken off");
    }
}
