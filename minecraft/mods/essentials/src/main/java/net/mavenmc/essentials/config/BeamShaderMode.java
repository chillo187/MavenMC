package net.mavenmc.essentials.config;

/** How loot beams are drawn. */
public enum BeamShaderMode {
    /** Glowing mode while a shader pack (Iris) is in use, vanilla mode otherwise. */
    AUTO,
    /** Always the glowing mode for shader packs. */
    ON,
    /** Always the vanilla mode. */
    OFF
}
