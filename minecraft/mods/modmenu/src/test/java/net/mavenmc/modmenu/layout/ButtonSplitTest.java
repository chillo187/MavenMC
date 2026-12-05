package net.mavenmc.modmenu.layout;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ButtonSplitTest {
    @Test
    void splitsFullWidthButtonIntoTwoHalvesWithGap() {
        ButtonSplit split = ButtonSplit.of(100, 200);

        assertEquals(98, split.anchorWidth());
        assertEquals(202, split.modsX());
        assertEquals(98, split.modsWidth());
        // Right edge stays where the original button ended.
        assertEquals(100 + 200, split.modsX() + split.modsWidth());
    }

    @Test
    void oddWidthKeepsRightEdge() {
        ButtonSplit split = ButtonSplit.of(0, 99);

        assertEquals(99, split.modsX() + split.modsWidth());
        assertEquals(99, split.anchorWidth() + ButtonSplit.GAP + split.modsWidth());
    }

    @Test
    void tooNarrowButtonIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ButtonSplit.of(0, 40));
    }
}
