package net.mavenmc.portals.design;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PortalFormTest {
    private static int count(boolean[][] mask) {
        int n = 0;
        for (boolean[] column : mask) {
            for (boolean cell : column) {
                n += cell ? 1 : 0;
            }
        }
        return n;
    }

    @Test
    void rectangleIsFull() {
        assertEquals(6, count(PortalForm.RECTANGLE.mask(2, 3)));
    }

    @Test
    void circleIsRoundAndSymmetric() {
        boolean[][] mask = PortalForm.CIRCLE.mask(7, 7);
        assertTrue(mask[3][3], "middle");
        assertTrue(mask[3][0] && mask[3][6] && mask[0][3] && mask[6][3], "edges of the cross");
        assertFalse(mask[0][0] || mask[6][6] || mask[0][6] || mask[6][0], "corners");
        for (int u = 0; u < 7; u++) {
            for (int v = 0; v < 7; v++) {
                assertEquals(mask[u][v], mask[6 - u][v], "mirror " + u + "/" + v);
                assertEquals(mask[u][v], mask[u][6 - v], "mirror " + u + "/" + v);
            }
        }
    }

    @Test
    void archHasStraightSidesAndARoundTop() {
        boolean[][] mask = PortalForm.ARCH.mask(5, 7);
        for (int u = 0; u < 5; u++) {
            assertTrue(mask[u][0] && mask[u][3], "straight part " + u);
        }
        assertTrue(mask[2][6], "top middle");
        assertFalse(mask[0][6] || mask[4][6], "top corners");
    }

    @Test
    void tinyFormsStayFull() {
        assertEquals(2, count(PortalForm.CIRCLE.mask(1, 2)));
        assertEquals(4, count(PortalForm.ARCH.mask(2, 2)));
    }

    @Test
    void sizes() {
        assertTrue(PortalForm.validSize(1, 21));
        assertFalse(PortalForm.validSize(0, 3));
        assertFalse(PortalForm.validSize(22, 3));
    }

    @Test
    void heartHasTwoLobesAndATip() {
        boolean[][] mask = PortalForm.HEART.mask(9, 8);
        assertTrue(mask[4][0], "tip in the middle");
        assertFalse(mask[0][0] || mask[8][0], "no bottom corners");
        assertTrue(mask[2][7] && mask[6][7], "two lobes on top");
        assertFalse(mask[4][7], "notch between the lobes");
    }
}
