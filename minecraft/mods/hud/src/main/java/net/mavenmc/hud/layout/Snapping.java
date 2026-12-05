package net.mavenmc.hud.layout;

import java.util.List;

/**
 * Snapping for the HUD editor: a dragged module jumps to a screen edge, the screen centre, the grid lines at a
 * third of the screen (left edge, centre or right edge of the module) or an edge of another module when it comes
 * within {@link #THRESHOLD} GUI pixels. Pure maths, unit-tested.
 */
public final class Snapping {
    /** Distance in GUI pixels at which a module snaps. */
    public static final int THRESHOLD = 4;

    private Snapping() {
    }

    /** Snapped top-left corner for a module of the given size whose top-left corner is at (x, y). */
    public static LayoutMath.Rect snap(int x, int y, int width, int height, int screenWidth, int screenHeight,
                                       List<LayoutMath.Rect> others) {
        int bestX = x;
        int bestDx = THRESHOLD + 1;
        int bestY = y;
        int bestDy = THRESHOLD + 1;

        // Screen edges and centre line.
        int[] xTargets = {0, screenWidth - width, (screenWidth - width) / 2};
        for (int target : xTargets) {
            int d = Math.abs(target - x);
            if (d < bestDx) {
                bestDx = d;
                bestX = target;
            }
        }
        int[] yTargets = {0, screenHeight - height, (screenHeight - height) / 2};
        for (int target : yTargets) {
            int d = Math.abs(target - y);
            if (d < bestDy) {
                bestDy = d;
                bestY = target;
            }
        }

        // Grid lines at one and two thirds of the screen (drawn as dotted lines in the editor).
        for (int line : gridLines(screenWidth)) {
            int[] xs = {line, line - width, line - width / 2};
            for (int target : xs) {
                int d = Math.abs(target - x);
                if (d < bestDx) {
                    bestDx = d;
                    bestX = target;
                }
            }
        }
        for (int line : gridLines(screenHeight)) {
            int[] ys = {line, line - height, line - height / 2};
            for (int target : ys) {
                int d = Math.abs(target - y);
                if (d < bestDy) {
                    bestDy = d;
                    bestY = target;
                }
            }
        }

        // Edges of other modules: align left/right edges, place side by side, align top/bottom, stack.
        for (LayoutMath.Rect other : others) {
            int[] xs = {other.x(), other.right() - width, other.right(), other.x() - width};
            for (int target : xs) {
                int d = Math.abs(target - x);
                if (d < bestDx) {
                    bestDx = d;
                    bestX = target;
                }
            }
            int[] ys = {other.y(), other.bottom() - height, other.bottom(), other.y() - height};
            for (int target : ys) {
                int d = Math.abs(target - y);
                if (d < bestDy) {
                    bestDy = d;
                    bestY = target;
                }
            }
        }
        int clampedX = width >= screenWidth ? 0 : Math.clamp(bestX, 0, screenWidth - width);
        int clampedY = height >= screenHeight ? 0 : Math.clamp(bestY, 0, screenHeight - height);
        return new LayoutMath.Rect(clampedX, clampedY, width, height);
    }

    /** Grid lines (one and two thirds) for a screen side of the given length. */
    public static int[] gridLines(int length) {
        return new int[]{length / 3, length * 2 / 3};
    }
}
