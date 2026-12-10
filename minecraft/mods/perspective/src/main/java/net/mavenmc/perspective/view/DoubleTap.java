package net.mavenmc.perspective.view;

/** Recognises a key tapped briefly and pressed again at once. Asked once per tick. */
public final class DoubleTap {
    private boolean pressed;
    private boolean tapped;
    private boolean active;
    private int ticks;

    /**
     * @param down   whether the key is held now
     * @param window longest first press and longest pause in ticks, 0 switches the double tap off
     * @return true from the second press until the key is released
     */
    public boolean update(boolean down, int window) {
        if (down != pressed) {
            if (down) {
                active = tapped && ticks <= window;
            } else {
                // A long press is no tap: who held the key and grabs it again does not mean a double tap.
                tapped = !active && ticks <= window;
                active = false;
            }
            pressed = down;
            ticks = 0;
        }
        ticks++;
        return active;
    }

    public void reset() {
        pressed = false;
        tapped = false;
        active = false;
        ticks = 0;
    }
}
