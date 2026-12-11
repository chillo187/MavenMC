package net.mavenmc.modmenu.client.settings;

import net.mavenmc.core.settings.ManagedConfig;
import net.minecraft.client.gui.screens.Screen;

/**
 * Former location of the True settings screen, kept so mods that open it by this class name (True HealthBar,
 * via reflection) keep working. The screen itself lives in True Core since 0.4.0:
 * {@link net.mavenmc.core.client.settings.TrueSettingsScreen}.
 */
public final class TrueSettingsScreen {
    private TrueSettingsScreen() {
    }

    /** Settings screen for the given config; returns to {@code parent} when closed. */
    public static Screen create(Screen parent, ManagedConfig<?> config) {
        return net.mavenmc.core.client.settings.TrueSettingsScreen.create(parent, config);
    }
}
