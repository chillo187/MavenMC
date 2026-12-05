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

    /** Whether an action with this cost (before the armor penalty) is affordable now. */
    public static boolean affords(float cost) {
        return state != null && state.stamina() >= cost * state.costFactor();
    }
}
