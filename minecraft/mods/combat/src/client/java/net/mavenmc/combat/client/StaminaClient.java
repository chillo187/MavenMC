package net.mavenmc.combat.client;

import net.mavenmc.combat.network.StaminaPayload;

/** Client copy of the own stamina (the server is authoritative; sent when it changes). */
public final class StaminaClient {
    private static StaminaPayload state;

    private StaminaClient() {
    }

    public static void accept(StaminaPayload payload) {
        state = payload;
    }

    public static void reset() {
        state = null;
    }

    /** Whether the server uses stamina (guard or rolls that cost stamina). */
    public static boolean used() {
        return state != null && state.used();
    }

    public static float stamina() {
        return state == null ? 0.0F : state.stamina();
    }

    public static float max() {
        return state == null ? 0.0F : state.max();
    }

    /** The wheel ran empty and is not yet a quarter full again (shown red; nothing that costs stamina works). */
    public static boolean exhausted() {
        return state != null && state.exhausted();
    }

    /** Whether an action that costs stamina can start now (it may take the rest and exhaust the player). */
    public static boolean affords(float cost) {
        return state != null && !state.exhausted() && state.stamina() > 0.0F;
    }
}
