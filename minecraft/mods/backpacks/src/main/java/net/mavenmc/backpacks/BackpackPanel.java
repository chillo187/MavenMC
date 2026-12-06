package net.mavenmc.backpacks;

/**
 * Whether the side panel is shown. Only the client changes it (panel button, recipe book); on a server it stays
 * true, so the panel slots there only depend on the worn backpack.
 */
public final class BackpackPanel {
    public static volatile boolean visible = true;

    private BackpackPanel() {
    }
}
