package net.mavenmc.portals.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class SeamlessStepTest {
    private static final Vec3 CENTER = new Vec3(10.0, 65.5, 20.5);
    private static final Vec3 NORMAL = new Vec3(0, 0, 1);

    private static Vec3 at(double x, double z) {
        return new Vec3(x, 66.1, z);
    }

    @Test
    void walkingInFromEitherSideReachesTheEntrySurface() {
        Vec3 fromSouth = SeamlessStep.reached(at(10.3, 21.0), at(10.3, 20.7), CENTER, NORMAL);
        assertNotNull(fromSouth);
        // Straight on at the portal's middle plane: the cell the eye is heading into.
        assertEquals(10.3, fromSouth.x, 1.0E-9);
        assertEquals(20.5, fromSouth.z, 1.0E-9);
        assertTrue(SeamlessStep.positiveSide(at(10.3, 21.0), CENTER, NORMAL));
        Vec3 fromNorth = SeamlessStep.reached(at(10.3, 20.0), at(10.3, 20.3), CENTER, NORMAL);
        assertNotNull(fromNorth);
        assertEquals(20.5, fromNorth.z, 1.0E-9);
        assertFalse(SeamlessStep.positiveSide(at(10.3, 20.0), CENTER, NORMAL));
    }

    @Test
    void aFastStepRightThroughCountsAsWell() {
        assertNotNull(SeamlessStep.reached(at(10.0, 22.0), at(10.0, 19.0), CENTER, NORMAL));
    }

    @Test
    void walkingSidewaysMeetsThePlaneWhereTheWayLeads() {
        Vec3 through = SeamlessStep.reached(at(9.0, 20.5 + 0.34), at(10.0, 20.5 + 0.14), CENTER, NORMAL);
        assertNotNull(through);
        assertEquals(9.5, through.x, 1.0E-9);
    }

    @Test
    void notYetThereAlreadyInsideOrLeavingDoesNotCount() {
        // Still in front of the entry surface.
        assertNull(SeamlessStep.reached(at(10.0, 21.5), at(10.0, 21.0), CENTER, NORMAL));
        // Already inside (just arrived from the other end) and walking out.
        assertNull(SeamlessStep.reached(at(10.0, 20.65), at(10.0, 20.9), CENTER, NORMAL));
        // Inside and walking on through the block: no second passage.
        assertNull(SeamlessStep.reached(at(10.0, 20.65), at(10.0, 20.4), CENTER, NORMAL));
        // Walking away.
        assertNull(SeamlessStep.reached(at(10.0, 20.9), at(10.0, 21.4), CENTER, NORMAL));
    }
}
