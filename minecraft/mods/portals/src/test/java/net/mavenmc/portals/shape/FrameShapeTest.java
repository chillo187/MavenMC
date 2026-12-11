package net.mavenmc.portals.shape;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import net.mavenmc.portals.shape.FrameShape.Axis;
import net.mavenmc.portals.shape.FrameShape.Kind;
import org.junit.jupiter.api.Test;

class FrameShapeTest {
    /** A tiny world in the x/y plane at z = 0: '#' frame, '.' inside, 'x' other block, ' ' outside air (inside kind). */
    private static FrameShape.Classifier plane(String... rows) {
        Set<String> frame = new HashSet<>();
        Set<String> inside = new HashSet<>();
        Set<String> other = new HashSet<>();
        for (int row = 0; row < rows.length; row++) {
            int y = rows.length - 1 - row;
            for (int x = 0; x < rows[row].length(); x++) {
                String key = x + "," + y;
                switch (rows[row].charAt(x)) {
                    case '#' -> frame.add(key);
                    case '.' -> inside.add(key);
                    case 'x' -> other.add(key);
                    default -> {
                    }
                }
            }
        }
        return (x, y, z) -> {
            String key = x + "," + y;
            if (z != 0 || other.contains(key)) {
                return Kind.OTHER;
            }
            return frame.contains(key) ? Kind.FRAME : Kind.INSIDE;
        };
    }

    @Test
    void aVanillaRectangleIsFound() {
        FrameShape.Classifier world = plane(
                "####",
                "#..#",
                "#..#",
                "#..#",
                "####");
        assertEquals(6, FrameShape.detect(world, 1, 1, 0, Axis.X, 441).orElseThrow().size());
    }

    @Test
    void anyClosedFormWorksWithoutCorners() {
        FrameShape.Classifier world = plane(
                " ### ",
                "#...#",
                "#.###",
                "#.#  ",
                " #   ");
        assertEquals(5, FrameShape.detect(world, 1, 1, 0, Axis.X, 441).orElseThrow().size());
    }

    @Test
    void aSingleBlockPortalIsAllowed() {
        FrameShape.Classifier world = plane(
                " # ",
                "#.#",
                " # ");
        assertEquals(1, FrameShape.detect(world, 1, 1, 0, Axis.X, 441).orElseThrow().size());
    }

    @Test
    void anOpenFrameIsNoPortal() {
        FrameShape.Classifier world = plane(
                "x###x",
                "x#..#x",
                "x#...x",
                "x####x");
        assertTrue(FrameShape.detect(world, 2, 1, 0, Axis.X, 441).isEmpty());
    }

    @Test
    void aWrongBlockInTheFrameIsNoPortal() {
        FrameShape.Classifier world = plane(
                "####",
                "#..x",
                "#..#",
                "####");
        assertTrue(FrameShape.detect(world, 1, 1, 0, Axis.X, 441).isEmpty());
    }

    @Test
    void theSizeLimitHolds() {
        FrameShape.Classifier world = plane(
                "#####",
                "#...#",
                "#...#",
                "#####");
        assertTrue(FrameShape.detect(world, 1, 1, 0, Axis.X, 5).isEmpty());
        assertEquals(6, FrameShape.detect(world, 1, 1, 0, Axis.X, 6).orElseThrow().size());
    }

    @Test
    void theOtherPlaneSeesNoClosedFrame() {
        FrameShape.Classifier world = plane(
                "####",
                "#..#",
                "####");
        assertTrue(FrameShape.detect(world, 1, 1, 0, Axis.Z, 441).isEmpty(), "in the z plane the neighbours are 'other'");
    }
}
