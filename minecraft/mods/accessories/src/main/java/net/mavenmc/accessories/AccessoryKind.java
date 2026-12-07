package net.mavenmc.accessories;

import java.util.List;

/**
 * The kinds of accessories and the Trinkets slots they go into (spec section 3). The slot ids are Trinkets'
 * default slots ({@code group/slot}); the back slot {@code chest/back} belongs to True Backpacks and is not used here.
 */
public enum AccessoryKind {
    HEAD_PIECE("head/hat"),
    GLASSES("head/face"),
    NECKLACE("chest/necklace"),
    /** One ring per hand (owner decision Q2): both ring slots accept every ring. */
    RING("hand/ring", "offhand/ring"),
    /** One slot for a pair of gloves (owner decision Q13). */
    GLOVES("hand/glove"),
    BELT("legs/belt"),
    /** Feet slot (owner decision Q17, 2026-12-06): popup at the boots slot. */
    SHOES("feet/shoes");

    /** The elytra slot (owner decisions Q1, Q12): holds the vanilla elytra, no own items. */
    public static final String ELYTRA_SLOT = "chest/elytra";

    private final List<String> slots;

    AccessoryKind(String... slots) {
        this.slots = List.of(slots);
    }

    /** Trinkets slot ids ({@code group/slot}) this kind can be worn in. */
    public List<String> slots() {
        return slots;
    }

    /** Every Trinkets slot True Accessories enables for players. */
    public static List<String> allSlots() {
        java.util.ArrayList<String> all = new java.util.ArrayList<>();
        for (AccessoryKind kind : values()) {
            all.addAll(kind.slots);
        }
        all.add(ELYTRA_SLOT);
        return List.copyOf(all);
    }
}
