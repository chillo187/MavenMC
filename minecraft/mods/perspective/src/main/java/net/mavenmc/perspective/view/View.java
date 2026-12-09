package net.mavenmc.perspective.view;

/** The views of the F5 key in their order (owner decision 2026-12-09; the free camera follows in package P3). */
public enum View {
    FIRST_PERSON,
    THIRD_PERSON,
    THIRD_PERSON_FRONT,
    SHOULDER;

    /** Name shown on the HUD: the owner's wording, the same in every game language. */
    public String displayName(Side side) {
        return switch (this) {
            case FIRST_PERSON -> "First-Person";
            case THIRD_PERSON -> "Third Person Vanilla";
            case THIRD_PERSON_FRONT -> "Third Person Frontal Vanilla";
            case SHOULDER -> side == Side.LEFT ? "Shoulder Surfing Left" : "Shoulder Surfing Right";
        };
    }
}
