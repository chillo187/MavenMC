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
                "legs/belt", "chest/cape"), AccessoryKind.allSlots());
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
            assertTrue(accessory.amount() != 0.0, accessory + " has no bonus");
            kinds.add(accessory.kind());
        }
        assertEquals(EnumSet.allOf(AccessoryKind.class), kinds);
    }
}
