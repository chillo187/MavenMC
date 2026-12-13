package net.mavenmc.portals.view;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class ViewWindowTest {
    /** A 2x3 opening in the plane z = 0, seen from 5 blocks south of it; the view goes north (towards -z). */
    private static ViewWindow window(Vec3 camera) {
        Vec3[] corners = {new Vec3(-1, 0, 0), new Vec3(1, 0, 0), new Vec3(1, 3, 0), new Vec3(-1, 3, 0)};
        Vec3 normal = new Vec3(0, 0, -1);
        return ViewWindow.of(camera, corners, new Vec3(0, 1.5, 0), normal, new Vec3(0, 1.5, -0.55));
    }

    private static boolean box(ViewWindow window, double x, double y, double z) {
        return window.touches(x, y, z, x + 16, y + 16, z + 16);
    }

    @Test
    void seesWhatLiesBehindTheOpening() {
        ViewWindow window = window(new Vec3(0, 1.6, 5));
        assertTrue(box(window, -8, -8, -40));
        assertTrue(box(window, -8, -8, -16));
    }

    @Test
    void skipsWhatLiesBesideAboveOrInFront() {
        ViewWindow window = window(new Vec3(0, 1.6, 5));
        // Far to the side at a short distance: outside the pyramid through the opening.
        assertFalse(box(window, 40, -8, -30));
        assertFalse(box(window, -60, -8, -30));
        assertFalse(box(window, -8, 60, -30));
        // In front of the cutting plane (between camera and opening, and behind the camera).
        assertFalse(box(window, -8, -8, 2));
        assertFalse(box(window, -8, -8, 30));
    }

    @Test
    void fromTheSideTheVisiblePartMovesToTheOtherSide() {
        // Standing left of the opening, the view through it goes to the right, and the other way round.
        ViewWindow fromLeft = window(new Vec3(-6, 1.6, 4));
        assertTrue(box(fromLeft, 30, -8, -40));
        assertFalse(box(fromLeft, -60, -8, -40));
        ViewWindow fromRight = window(new Vec3(6, 1.6, 4));
        assertTrue(box(fromRight, -46, -8, -40));
        assertFalse(box(fromRight, 44, -8, -40));
    }

    @Test
    void cameraInTheOpeningsPlaneOnlyCuts() {
        // Walking through: no pyramid can be built, only the cutting plane is left – nothing may go missing.
        ViewWindow window = window(new Vec3(0.3, 1.6, 0));
        assertTrue(box(window, 40, -8, -30));
        assertTrue(box(window, -60, -8, -30));
        assertFalse(box(window, -8, -8, 30));
    }
}
