package net.mavenmc.modmenu.layout;

/**
 * Splits an existing button horizontally to make room for the "Mods" button next to it.
 *
 * @param anchorWidth new width of the existing (left) button
 * @param modsX       x position of the new "Mods" button
 * @param modsWidth   width of the new "Mods" button
 */
public record ButtonSplit(int anchorWidth, int modsX, int modsWidth) {
    public static final int GAP = 4;

    /** Splits a button at {@code x} with width {@code width} into two halves with a {@link #GAP} between them. */
    public static ButtonSplit of(int x, int width) {
        if (width < 2 * 20 + GAP) {
            throw new IllegalArgumentException("button too narrow to split: " + width);
        }
        int left = (width - GAP) / 2;
        int right = width - GAP - left;
        return new ButtonSplit(left, x + left + GAP, right);
    }
}
