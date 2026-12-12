package net.mavenmc.essentials.building;

/**
 * Rules of the server in use on this side (packages B2, B3 and G2). The server takes them from its config and tells every client
 * with True Essentials, because climbing and block shapes are also predicted on the client; on a server without the
 * mod everything stays vanilla.
 */
public final class BuildRules {
    public static final Rules VANILLA = new Rules(false, false, false, false, false, false);

    /**
     * @param armorLimit40   armor value up to 40 (package G2)
     * @param armorStandMenu right click on an armor stand's base plate opens its inventory (package B4)
     */
    public record Rules(boolean freeLadders, boolean climbableChains, boolean extendDownward, boolean connectFences,
                        boolean armorLimit40, boolean armorStandMenu) {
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
