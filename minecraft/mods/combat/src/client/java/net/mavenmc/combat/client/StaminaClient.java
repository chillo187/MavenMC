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

    /** Whether an action with this cost (before the armor penalty) is affordable now (it needs its full cost). */
    public static boolean affords(float cost) {
        return state != null && !state.exhausted() && state.stamina() >= cost * state.costFactor() - 0.05F;
    }

    /** Armor factor on stamina costs (for the roll tiles). */
    public static float costFactor() {
        return state == null ? 1.0F : state.costFactor();
    }
}
