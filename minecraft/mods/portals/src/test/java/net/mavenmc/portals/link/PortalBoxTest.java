package net.mavenmc.portals.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class PortalBoxTest {
    @Test
    void findsTheWholePortalFromAnyBlock() {
        // A 2 x 3 portal in the x/y plane at x 10..11, y 64..66, z 5, plus an unrelated portal block further away.
        PortalBox.PortalTest test = (x, y, z) -> (z == 5 && x >= 10 && x <= 11 && y >= 64 && y <= 66) || (x == 20 && y == 64 && z == 5);
        PortalBox expected = new PortalBox(10, 64, 5, 11, 66, 5);
        assertEquals(expected, PortalBox.find(test, 10, 64, 5).orElseThrow());
        assertEquals(expected, PortalBox.find(test, 11, 66, 5).orElseThrow());
    }

    @Test
    void noPortalNoBox() {
        assertTrue(PortalBox.find((x, y, z) -> false, 0, 0, 0).isEmpty());
    }

    @Test
    void aHugeStructureIsReadOnlyUpToTheLimit() {
        AtomicInteger reads = new AtomicInteger();
        PortalBox.PortalTest everywhere = (x, y, z) -> {
            reads.incrementAndGet();
            return z == 0;
        };
        PortalBox.find(everywhere, 0, 0, 0);
        assertTrue(reads.get() < PortalBox.MAX_BLOCKS * 6 + 7, "reads: " + reads.get());
    }
}
