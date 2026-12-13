package net.mavenmc.portals.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class ViewPlaceTest {
    private static final Vec3 FROM = new Vec3(0.5, 65, 0.5);
    private static final Vec3 TO = new Vec3(100.5, 70, 40.5);
    /** The near portal runs along x, so its plane faces north/south. */
    private static final Vec3 FROM_NORMAL = new Vec3(0, 0, 1);

    private static void assertVec(Vec3 expected, Vec3 actual) {
        assertEquals(expected.x, actual.x, 1.0E-9);
        assertEquals(expected.y, actual.y, 1.0E-9);
        assertEquals(expected.z, actual.z, 1.0E-9);
    }

    @Test
    void sameDirectionKeepsTheOffset() {
        Vec3 eye = FROM.add(0.8, 0.3, 5);
        assertVec(TO.add(0.8, 0.3, 5), ViewPlace.camera(eye, FROM, TO, false));
        // Looking north through the portal: the cut faces north as well.
        assertVec(new Vec3(0, 0, -1), ViewPlace.cutNormal(eye, FROM, FROM_NORMAL, false));
    }

    @Test
    void turnedPortalPutsTheCameraInFrontOfTheOtherPortalNotInItsPlane() {
        // South of the near portal, looking north; the other portal runs along z (its plane faces east/west).
        for (double side : new double[] {-0.8, 0.0, 0.8}) {
            Vec3 eye = FROM.add(side, 0, 5);
            Vec3 camera = ViewPlace.camera(eye, FROM, TO, true);
            // 5 blocks west of the other portal, whatever the player's sideways position.
            assertEquals(TO.x - 5, camera.x, 1.0E-9);
            Vec3 normal = ViewPlace.cutNormal(eye, FROM, FROM_NORMAL, true);
            // The cut always faces east, away from the camera: stepping left or right must not flip it.
            assertVec(new Vec3(1, 0, 0), normal);
            Vec3 point = ViewPlace.cutPoint(TO, normal);
            assertTrue(normal.dot(point.subtract(camera)) > 0, "the camera stands in front of the cut");
        }
    }

    @Test
    void turnedCameraMovesLikeThePlayer() {
        Vec3 eye = FROM.add(0, 0, 5);
        Vec3 camera = ViewPlace.camera(eye, FROM, TO, true);
        // Player looks north, the turned camera looks east: a step forward (north) is a step east,
        // a step to the left (west) is a step north.
        assertVec(camera.add(1, 0, 0), ViewPlace.camera(eye.add(0, 0, -1), FROM, TO, true));
        assertVec(camera.add(0, 0, -1), ViewPlace.camera(eye.add(-1, 0, 0), FROM, TO, true));
    }

    @Test
    void fromTheOtherSideTheCutFlipsWithThePlayer() {
        Vec3 eye = FROM.add(0, 0, -5);
        assertVec(new Vec3(0, 0, 1), ViewPlace.cutNormal(eye, FROM, FROM_NORMAL, false));
        assertVec(new Vec3(-1, 0, 0), ViewPlace.cutNormal(eye, FROM, FROM_NORMAL, true));
    }

    @Test
    void theEntrySurfaceLandsOnTheExitSurface() {
        // Same direction: the eye reaches the entry surface south of the near portal, looking north.
        Vec3 eye = FROM.add(0.4, 0.2, ViewPlace.TRIGGER);
        Vec3 normal = ViewPlace.cutNormal(eye, FROM, FROM_NORMAL, false);
        Vec3 arrived = ViewPlace.carry(eye, FROM, ViewPlace.passage(TO, normal), false);
        // Just behind the other portal's block, same place sideways and in height.
        assertVec(TO.add(0.4, 0.2, -ViewPlace.EXIT), arrived);
        // The cut of the picture lies exactly there: what the camera showed is what the player sees after the step.
        assertEquals(0.0, normal.dot(arrived.subtract(ViewPlace.cutPoint(TO, normal))), 1.0E-9);
    }

    @Test
    void theTurnedPassageComesOutBehindTheOtherPortalToo() {
        Vec3 eye = FROM.add(0.4, 0.2, ViewPlace.TRIGGER);
        Vec3 normal = ViewPlace.cutNormal(eye, FROM, FROM_NORMAL, true);
        Vec3 arrived = ViewPlace.carry(eye, FROM, ViewPlace.passage(TO, normal), true);
        // The other portal faces east/west: out on its east side; "0.4 to the right" of north becomes 0.4 south.
        assertVec(TO.add(ViewPlace.EXIT, 0.2, 0.4), arrived);
    }

    @Test
    void thereAndBackEndsWhereItStarted() {
        Vec3 eye = FROM.add(0.3, 0, ViewPlace.TRIGGER);
        Vec3 out = ViewPlace.cutNormal(eye, FROM, FROM_NORMAL, false);
        Vec3 arrived = ViewPlace.carry(eye, FROM, ViewPlace.passage(TO, out), false);
        // Turn around, walk back in from behind: reach the entry surface on that side.
        Vec3 backEye = arrived.add(0, 0, -(ViewPlace.TRIGGER - ViewPlace.EXIT));
        Vec3 back = ViewPlace.cutNormal(backEye, TO, FROM_NORMAL, false);
        Vec3 home = ViewPlace.carry(backEye, TO, ViewPlace.passage(FROM, back), false);
        assertVec(FROM.add(0.3, 0, ViewPlace.EXIT), home);
    }
}
