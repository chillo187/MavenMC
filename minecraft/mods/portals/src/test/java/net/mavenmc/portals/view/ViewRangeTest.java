package net.mavenmc.portals.view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ViewRangeTest {
    @Test
    void nearPortalsAreShown() {
        assertTrue(ViewRange.reachable(0, 0, 20, -20, 12));
        assertTrue(ViewRange.reachable(0, 0, 10 * 16 + 15, 0, 12));
    }

    @Test
    void portalsNearTheEdgeOfTheLoadedAreaAreNot() {
        assertFalse(ViewRange.reachable(0, 0, 11 * 16, 0, 12));
        assertFalse(ViewRange.reachable(0, 0, 0, -11 * 16 - 1, 12));
        assertFalse(ViewRange.reachable(0, 0, 500, 500, 32 - 2 - 1));
    }

    @Test
    void negativeCoordinatesUseTheRightChunk() {
        assertTrue(ViewRange.reachable(-1, -1, -3 * 16, -16, 5));
        assertFalse(ViewRange.reachable(-1, -1, -4 * 16 - 1, -16, 5));
    }
}
