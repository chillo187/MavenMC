package net.mavenmc.hud.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LayoutMathTest {
    @Test
    void cornersMeasureOffsetsTowardsTheInside() {
        assertEquals(new LayoutMath.Rect(4, 6, 50, 10), LayoutMath.place(Anchor.TOP_LEFT, 4, 6, 50, 10, 400, 300));
        assertEquals(new LayoutMath.Rect(346, 284, 50, 10), LayoutMath.place(Anchor.BOTTOM_RIGHT, 4, 6, 50, 10, 400, 300));
        assertEquals(new LayoutMath.Rect(175, 145, 50, 10), LayoutMath.place(Anchor.CENTER, 0, 0, 50, 10, 400, 300));
    }

    @Test
    void rightAnchoredModuleStaysAtTheEdgeWhenTheWindowGrows() {
        LayoutMath.Rect small = LayoutMath.place(Anchor.TOP_RIGHT, 4, 4, 50, 10, 400, 300);
        LayoutMath.Rect big = LayoutMath.place(Anchor.TOP_RIGHT, 4, 4, 50, 10, 900, 500);
        assertEquals(4, 400 - small.right());
        assertEquals(4, 900 - big.right());
    }

    @Test
    void modulesAreKeptInsideTheScreen() {
        assertEquals(new LayoutMath.Rect(350, 0, 50, 10), LayoutMath.place(Anchor.TOP_LEFT, 1000, -20, 50, 10, 400, 300));
        assertEquals(new LayoutMath.Rect(0, 145, 500, 10), LayoutMath.place(Anchor.CENTER, 0, 0, 500, 10, 400, 300));
    }

    @Test
    void fromRectRoundTripsForEveryScreenThird() {
        int[][] corners = {{3, 5}, {180, 7}, {330, 2}, {9, 140}, {170, 150}, {340, 145}, {1, 280}, {175, 285}, {345, 288}};
        for (int[] corner : corners) {
            LayoutMath.Position position = LayoutMath.fromRect(corner[0], corner[1], 50, 10, 400, 300);
            LayoutMath.Rect placed = LayoutMath.place(position.anchor(), position.offsetX(), position.offsetY(), 50, 10, 400, 300);
            assertEquals(corner[0], placed.x(), "x for " + position);
            assertEquals(corner[1], placed.y(), "y for " + position);
        }
    }

    @Test
    void fromRectPicksTheAnchorOfTheModuleCentre() {
        assertEquals(Anchor.TOP_LEFT, LayoutMath.fromRect(3, 5, 50, 10, 400, 300).anchor());
        assertEquals(Anchor.BOTTOM_RIGHT, LayoutMath.fromRect(345, 288, 50, 10, 400, 300).anchor());
        assertEquals(Anchor.MIDDLE_LEFT, LayoutMath.fromRect(9, 140, 50, 10, 400, 300).anchor());
    }

    @Test
    void scaleCombinesGlobalAndModuleSize() {
        assertEquals(0.9f, LayoutMath.scaleFactor(90, 100), 1e-6);
        assertEquals(1.5f, LayoutMath.scaleFactor(150, 100), 1e-6);
        assertEquals(0.75f, LayoutMath.scaleFactor(50, 150), 1e-6);
        assertEquals(23, LayoutMath.scaled(25, 0.9f));
    }
}
