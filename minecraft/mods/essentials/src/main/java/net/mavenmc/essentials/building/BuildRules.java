package net.mavenmc.essentials.building;

/**
 * Building rules in use on this side (packages B2 and B3). The server takes them from its config and tells every client
 * with True Essentials, because climbing and block shapes are also predicted on the client; on a server without the
 * mod everything stays vanilla.
 */
public final class BuildRules {
    public static final Rules VANILLA = new Rules(false, false, false, false);

    public record Rules(boolean freeLadders, boolean climbableChains, boolean extendDownward, boolean connectFences) {
    }

    private static volatile Rules current = VANILLA;

    private BuildRules() {
    }

    public static Rules current() {
        return current;
    }

    public static void set(Rules rules) {
        current = rules;
    }
}
