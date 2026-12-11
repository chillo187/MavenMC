package net.mavenmc.portals.color;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class PortalColorTest {
    /** The 16 vanilla dye names. */
    private static final List<String> DYES = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink",
            "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");

    @Test
    void everyDyeHasAColorAndPurpleIsTheVanillaPortal() {
        for (String dye : DYES) {
            PortalColor color = PortalColor.ofDye(dye);
            if (dye.equals("purple")) {
                assertEquals(PortalColor.VANILLA, color);
            } else {
                assertEquals(dye, color.getSerializedName());
            }
        }
        assertEquals(DYES.size(), PortalColor.values().length, "vanilla + 15 dye colours");
    }

    @Test
    void vanillaIsTheFirstValueSoNewPortalsStayPurple() {
        assertEquals(PortalColor.VANILLA, PortalColor.values()[0]);
    }

    @Test
    void particleColorsAreValidChannels() {
        for (PortalColor color : PortalColor.values()) {
            for (float channel : new float[] {color.red(), color.green(), color.blue()}) {
                assertEquals(true, channel >= 0F && channel <= 1F, color + " channel " + channel);
            }
        }
    }
}
