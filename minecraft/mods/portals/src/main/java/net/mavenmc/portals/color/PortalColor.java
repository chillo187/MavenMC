package net.mavenmc.portals.color;

import net.minecraft.util.StringRepresentable;

/**
 * Colour of a nether portal (TP4b, owner decision 2026-12-11: one portal block with a colour property and ready-made
 * textures, reference Portals: Relinked). {@code VANILLA} is the original purple portal; purple dye restores it. The
 * particle colours are the bright parts of each texture, so particles match the surface.
 */
public enum PortalColor implements StringRepresentable {
    VANILLA("vanilla", 0.90F, 0.30F, 1.00F),
    WHITE("white", 0.98F, 0.99F, 0.99F),
    ORANGE("orange", 0.98F, 0.52F, 0.12F),
    MAGENTA("magenta", 0.82F, 0.32F, 0.78F),
    LIGHT_BLUE("light_blue", 0.24F, 0.74F, 0.89F),
    YELLOW("yellow", 0.99F, 0.89F, 0.25F),
    LIME("lime", 0.52F, 0.82F, 0.13F),
    PINK("pink", 0.97F, 0.57F, 0.70F),
    GRAY("gray", 0.30F, 0.34F, 0.35F),
    LIGHT_GRAY("light_gray", 0.65F, 0.65F, 0.62F),
    CYAN("cyan", 0.09F, 0.64F, 0.64F),
    BLUE("blue", 0.26F, 0.29F, 0.73F),
    BROWN("brown", 0.54F, 0.35F, 0.20F),
    GREEN("green", 0.39F, 0.51F, 0.09F),
    RED("red", 0.74F, 0.19F, 0.16F),
    BLACK("black", 0.14F, 0.14F, 0.16F);

    private final String name;
    private final float red;
    private final float green;
    private final float blue;

    PortalColor(String name, float red, float green, float blue) {
        this.name = name;
        this.red = red;
        this.green = green;
        this.blue = blue;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public float red() {
        return red;
    }

    public float green() {
        return green;
    }

    public float blue() {
        return blue;
    }

    /** The portal colour of a dye, by the dye's name ("purple" gives the vanilla portal back). */
    public static PortalColor ofDye(String dyeName) {
        for (PortalColor color : values()) {
            if (color.name.equals(dyeName)) {
                return color;
            }
        }
        return VANILLA;
    }
}
