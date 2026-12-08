package net.mavenmc.backpacks;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BackpackSlotsTest {
    @Test
    void startsWithOneRowOfFiftyFour() {
        assertEquals(9, BackpackSlots.START);
        assertEquals(54, BackpackSlots.MAX);
    }

    @Test
    void costGrowsByRow() {
        assertEquals(1, BackpackSlots.costOfNext(9));
        assertEquals(1, BackpackSlots.costOfNext(17));
        assertEquals(2, BackpackSlots.costOfNext(18));
        assertEquals(5, BackpackSlots.costOfNext(53));
        assertEquals(-1, BackpackSlots.costOfNext(54));
    }

    @Test
    void allSlotsCost135Levels() {
        assertEquals(135, BackpackSlots.totalCost());
    }

    @Test
    void designsMapToItemIds() {
        assertEquals("leather_backpack", BackpackDesign.LEATHER.itemId());
        assertEquals("netherite_backpack", BackpackDesign.NETHERITE.itemId());
    }
}
