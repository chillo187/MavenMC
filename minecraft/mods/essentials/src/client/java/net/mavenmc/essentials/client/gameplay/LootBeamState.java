package net.mavenmc.essentials.client.gameplay;

/** Added to the item entity render state: the beam colour (ARGB, 0 = no beam). */
public interface LootBeamState {
    int trueEssentials$beamColor();

    void trueEssentials$setBeamColor(int color);
}
