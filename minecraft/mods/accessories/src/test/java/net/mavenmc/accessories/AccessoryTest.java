package net.mavenmc.accessories;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AccessoryTest {
    @Test
    void slotsFollowTheOwnerDecisions() {
        assertEquals(List.of("head/hat", "head/face", "chest/necklace", "hand/ring", "offhand/ring", "hand/glove",
                "legs/belt", "feet/shoes", "chest/elytra"), AccessoryKind.allSlots());
        assertEquals(2, AccessoryKind.RING.slots().size(), "one ring per hand");
        assertEquals(1, AccessoryKind.GLOVES.slots().size(), "one slot for a pair of gloves");
    }

    @Test
    void backSlotStaysWithTrueBackpacks() {
        assertFalse(AccessoryKind.allSlots().contains("chest/back"));
    }

    @Test
    void itemIdsAreUniqueAndEveryKindHasAnItem() {
        Set<String> ids = new HashSet<>();
        EnumSet<AccessoryKind> kinds = EnumSet.noneOf(AccessoryKind.class);
        for (Accessory accessory : Accessory.values()) {
            assertTrue(ids.add(accessory.itemId()), "duplicate id " + accessory.itemId());
            assertTrue(accessory.itemId().matches("[a-z_]+"), accessory.itemId());
            assertFalse(accessory.bonuses().isEmpty() && accessory.abilities().isEmpty(),
                    accessory + " has neither a bonus nor an ability");
            Set<String> attributes = new HashSet<>();
            for (Accessory.Bonus bonus : accessory.bonuses()) {
                assertTrue(bonus.amount() != 0.0, accessory + " has a zero bonus");
                assertTrue(attributes.add(bonus.attribute()), accessory + " names an attribute twice");
            }
            kinds.add(accessory.kind());
        }
        assertEquals(EnumSet.allOf(AccessoryKind.class), kinds);
    }

    @Test
    void approvedListIsComplete() {
        // Spec section 4 (5 rings, 6 necklaces, 3 head pieces, 3 glasses, 4 belts, 3 gloves, 4 shoes) plus S2
        // (decision 40: 3 head pieces, 2 necklaces, 3 belts, 4 gloves, 3 shoes) plus S5 (decision 46: 1 head piece,
        // 2 necklaces, 1 shoes).
        int[] expected = {7, 3, 10, 5, 7, 7, 8};
        AccessoryKind[] order = {AccessoryKind.HEAD_PIECE, AccessoryKind.GLASSES, AccessoryKind.NECKLACE,
                AccessoryKind.RING, AccessoryKind.BELT, AccessoryKind.GLOVES, AccessoryKind.SHOES};
        for (int i = 0; i < order.length; i++) {
            AccessoryKind kind = order[i];
            long count = java.util.Arrays.stream(Accessory.values()).filter(a -> a.kind() == kind).count();
            assertEquals(expected[i], count, kind.name());
        }
    }

    @Test
    void bonusesStaySmall() {
        // "Vanilla++": no single bonus is larger than 1 point / +100 % (the Crystal Heart's 5 hearts are an owner
        // decision of 2026-12-09); stamina is counted in
        // points of a 100-point wheel (start 25), so up to +15 points.
        for (Accessory accessory : Accessory.values()) {
            for (Accessory.Bonus bonus : accessory.bonuses()) {
                double limit = switch (bonus.attribute()) {
                    case "max_health" -> 10.0;   // Crystal Heart, Artifacts value (owner decision 2026-12-09)
                    case "true_combat:max_stamina" -> 15.0;
                    case "oxygen_bonus" -> 1.5;   // Charm of Sinking, Artifacts value
                    default -> 1.0;
                };
                assertTrue(Math.abs(bonus.amount()) <= limit, accessory + " " + bonus);
            }
        }
    }
}
