package net.mavenmc.essentials.client.inventory;

/** Position of a container screen; implemented by a mixin on {@code AbstractContainerScreen}. */
public interface ScreenPosition {
    int trueEssentials$left();

    int trueEssentials$top();
}
