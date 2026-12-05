package net.mavenmc.hud.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class SnappingTest {
    private static final int W = 400;
    private static final int H = 300;

    @Test
    void snapsToScreenEdgesAndCentre() {
        assertEquals(new LayoutMath.Rect(0, 0, 50, 10), Snapping.snap(3, 2, 50, 10, W, H, List.of()));
        assertEquals(new LayoutMath.Rect(350, 290, 50, 10), Snapping.snap(348, 287, 50, 10, W, H, List.of()));
        assertEquals(new LayoutMath.Rect(175, 100, 50, 10), Snapping.snap(177, 100, 50, 10, W, H, List.of()));
    }

    @Test
    void staysWhereItIsWhenNothingIsNear() {
        assertEquals(new LayoutMath.Rect(100, 100, 50, 10), Snapping.snap(100, 100, 50, 10, W, H, List.of()));
    }

    @Test
    void stacksBelowAndAlignsWithAnotherModule() {
        LayoutMath.Rect other = new LayoutMath.Rect(60, 40, 80, 20);
        // 2 px right of the other's left edge and 3 px below its bottom → aligned left, directly below.
        assertEquals(new LayoutMath.Rect(60, 60, 50, 10), Snapping.snap(62, 63, 50, 10, W, H, List.of(other)));
        // Next to it on the right, top edges aligned.
        assertEquals(new LayoutMath.Rect(140, 40, 50, 10), Snapping.snap(143, 38, 50, 10, W, H, List.of(other)));
    }

    @Test
    void neverLeavesTheScreen() {
        assertEquals(new LayoutMath.Rect(350, 0, 50, 10), Snapping.snap(500, -40, 50, 10, W, H, List.of()));
    }

    @Test
    void snapsToTheGridLines() {
        // Left edge to the line at one third (133), centre to the line at two thirds (266 - 25 = 241).
        assertEquals(new LayoutMath.Rect(133, 50, 50, 10), Snapping.snap(130, 50, 50, 10, W, H, List.of()));
        assertEquals(new LayoutMath.Rect(241, 50, 50, 10), Snapping.snap(243, 50, 50, 10, W, H, List.of()));
    }
}
