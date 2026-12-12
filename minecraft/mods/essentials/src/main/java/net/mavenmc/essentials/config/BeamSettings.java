package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Loot beams (package G3, port of Loot Beams by Vitral with parts of LootBeams 3.6.1 and 1.20.1): the look.
 *
 * @param enabled beams on or off (also the toggle key)
 * @param mode which items get a beam
 * @param colorSource colour by tier or from the item texture
 * @param range beams within this many blocks
 * @param height beam height in blocks
 * @param width beam width in percent
 * @param groundGlow size of the ground glow in percent, 0 = off
 * @param motes amount of rising motes in percent, 0 = off
 * @param showBeam the beam itself; off leaves the ground glow and the rising motes
 * @param glowPulse the ground glow pulses
 * @param fadeNear the beam fades when you stand next to the item
 * @param groundOnly beam only once the item lies on the ground (or in water)
 * @param shorterCommon white beams of ordinary items are shorter
 * @param nameOnLook name and count of an item you look at
 * @param dropSound sound when a valuable item lands
 * @param shaderMode how the beam is drawn: for shader packs (glowing) or vanilla; auto follows Iris
 */
public record BeamSettings(boolean enabled,
        BeamMode mode,
        BeamColorSource colorSource,
        int range,
        int height,
        int width,
        int groundGlow,
        int motes,
        boolean showBeam,
        boolean glowPulse,
        boolean fadeNear,
        boolean groundOnly,
        boolean shorterCommon,
        boolean nameOnLook,
        boolean dropSound,
        BeamShaderMode shaderMode) {
    public static final int MIN_RANGE = 4;
    public static final int MAX_RANGE = 256;
    public static final int MAX_HEIGHT = 32;
    public static final int MIN_WIDTH = 20;
    public static final int MAX_WIDTH = 400;
    public static final int MAX_SCALE = 300;
    public static final BeamSettings DEFAULTS = new BeamSettings(true, BeamMode.ALL, BeamColorSource.TIER, 48, 1, 20, 25, 100, true, true, true, true, true, true, false, BeamShaderMode.AUTO);

    static final MapCodec<BeamSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "enabled", DEFAULTS.enabled).forGetter(BeamSettings::enabled),
            ConfigField.of(ConfigField.enumCodec(BeamMode.class), "mode", DEFAULTS.mode).forGetter(BeamSettings::mode),
            ConfigField.of(ConfigField.enumCodec(BeamColorSource.class), "colorSource", DEFAULTS.colorSource).forGetter(BeamSettings::colorSource),
            ConfigField.of(Codec.intRange(MIN_RANGE, MAX_RANGE), "range", DEFAULTS.range).forGetter(BeamSettings::range),
            ConfigField.of(Codec.intRange(1, MAX_HEIGHT), "height", DEFAULTS.height).forGetter(BeamSettings::height),
            ConfigField.of(Codec.intRange(MIN_WIDTH, MAX_WIDTH), "width", DEFAULTS.width).forGetter(BeamSettings::width),
            ConfigField.of(Codec.intRange(0, MAX_SCALE), "groundGlow", DEFAULTS.groundGlow).forGetter(BeamSettings::groundGlow),
            ConfigField.of(Codec.intRange(0, MAX_SCALE), "motes", DEFAULTS.motes).forGetter(BeamSettings::motes),
            ConfigField.of(Codec.BOOL, "showBeam", DEFAULTS.showBeam).forGetter(BeamSettings::showBeam),
            ConfigField.of(Codec.BOOL, "glowPulse", DEFAULTS.glowPulse).forGetter(BeamSettings::glowPulse),
            ConfigField.of(Codec.BOOL, "fadeNear", DEFAULTS.fadeNear).forGetter(BeamSettings::fadeNear),
            ConfigField.of(Codec.BOOL, "groundOnly", DEFAULTS.groundOnly).forGetter(BeamSettings::groundOnly),
            ConfigField.of(Codec.BOOL, "shorterCommon", DEFAULTS.shorterCommon).forGetter(BeamSettings::shorterCommon),
            ConfigField.of(Codec.BOOL, "nameOnLook", DEFAULTS.nameOnLook).forGetter(BeamSettings::nameOnLook),
            ConfigField.of(Codec.BOOL, "dropSound", DEFAULTS.dropSound).forGetter(BeamSettings::dropSound),
            ConfigField.of(ConfigField.enumCodec(BeamShaderMode.class), "shaderMode", DEFAULTS.shaderMode).forGetter(BeamSettings::shaderMode)
    ).apply(instance, BeamSettings::new));

    public BeamSettings withEnabled(boolean value) {
        return new BeamSettings(value, mode, colorSource, range, height, width, groundGlow, motes, showBeam, glowPulse, fadeNear, groundOnly, shorterCommon, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withMode(BeamMode value) {
        return new BeamSettings(enabled, value, colorSource, range, height, width, groundGlow, motes, showBeam, glowPulse, fadeNear, groundOnly, shorterCommon, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withColorSource(BeamColorSource value) {
        return new BeamSettings(enabled, mode, value, range, height, width, groundGlow, motes, showBeam, glowPulse, fadeNear, groundOnly, shorterCommon, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withRange(int value) {
        return new BeamSettings(enabled, mode, colorSource, value, height, width, groundGlow, motes, showBeam, glowPulse, fadeNear, groundOnly, shorterCommon, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withHeight(int value) {
        return new BeamSettings(enabled, mode, colorSource, range, value, width, groundGlow, motes, showBeam, glowPulse, fadeNear, groundOnly, shorterCommon, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withWidth(int value) {
        return new BeamSettings(enabled, mode, colorSource, range, height, value, groundGlow, motes, showBeam, glowPulse, fadeNear, groundOnly, shorterCommon, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withGroundGlow(int value) {
        return new BeamSettings(enabled, mode, colorSource, range, height, width, value, motes, showBeam, glowPulse, fadeNear, groundOnly, shorterCommon, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withMotes(int value) {
        return new BeamSettings(enabled, mode, colorSource, range, height, width, groundGlow, value, showBeam, glowPulse, fadeNear, groundOnly, shorterCommon, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withShowBeam(boolean value) {
        return new BeamSettings(enabled, mode, colorSource, range, height, width, groundGlow, motes, value, glowPulse, fadeNear, groundOnly,
                shorterCommon, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withGlowPulse(boolean value) {
        return new BeamSettings(enabled, mode, colorSource, range, height, width, groundGlow, motes, showBeam, value, fadeNear, groundOnly, shorterCommon, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withFadeNear(boolean value) {
        return new BeamSettings(enabled, mode, colorSource, range, height, width, groundGlow, motes, showBeam, glowPulse, value, groundOnly, shorterCommon, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withGroundOnly(boolean value) {
        return new BeamSettings(enabled, mode, colorSource, range, height, width, groundGlow, motes, showBeam, glowPulse, fadeNear, value, shorterCommon, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withShorterCommon(boolean value) {
        return new BeamSettings(enabled, mode, colorSource, range, height, width, groundGlow, motes, showBeam, glowPulse, fadeNear, groundOnly, value, nameOnLook, dropSound, shaderMode);
    }

    public BeamSettings withNameOnLook(boolean value) {
        return new BeamSettings(enabled, mode, colorSource, range, height, width, groundGlow, motes, showBeam, glowPulse, fadeNear, groundOnly, shorterCommon, value, dropSound, shaderMode);
    }

    public BeamSettings withDropSound(boolean value) {
        return new BeamSettings(enabled, mode, colorSource, range, height, width, groundGlow, motes, showBeam, glowPulse, fadeNear, groundOnly, shorterCommon, nameOnLook, value, shaderMode);
    }

    public BeamSettings withShaderMode(BeamShaderMode value) {
        return new BeamSettings(enabled, mode, colorSource, range, height, width, groundGlow, motes, showBeam, glowPulse, fadeNear, groundOnly,
                shorterCommon, nameOnLook, dropSound, value);
    }
}
