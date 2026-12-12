package net.mavenmc.essentials.client.beam;

/** Added to the item entity render state: the loot beam of this frame. */
public interface BeamState {
    /** ARGB colour, 0 = no beam. */
    int trueEssentials$beamColour();

    float trueEssentials$beamTime();

    float trueEssentials$beamFade();

    float trueEssentials$beamLength();

    void trueEssentials$setBeam(int colour, float time, float fade, float length);

    /** Glowing motes of the shader mode (null if none) and the partial tick of the frame. */
    java.util.List<Motes.Mote> trueEssentials$motes();

    float trueEssentials$partialTick();

    void trueEssentials$setMotes(java.util.List<Motes.Mote> motes, float partialTick);
}
