package net.mavenmc.perspective.view;

/** Shoulder the camera looks over. */
public enum Side {
    LEFT,
    RIGHT;

    public Side other() {
        return this == LEFT ? RIGHT : LEFT;
    }
}
