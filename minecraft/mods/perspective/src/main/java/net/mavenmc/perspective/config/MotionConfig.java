package net.mavenmc.perspective.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.function.Consumer;
import net.mavenmc.core.config.ConfigField;

/**
 * Settings of the elytra flight and of mounts, stored beside the other settings in the same file.
 *
 * @param elytraFlight     rolling and looping while gliding
 * @param rollSensitivity  percent
 * @param pitchSensitivity percent
 * @param yawSensitivity   percent
 * @param smoothing        0 = direct, 100 = very soft
 * @param banking          how strongly a tilted character turns into the curve, percent
 * @param invertPitch      mouse up = nose down
 * @param swapRollAndYaw   the mouse yaws, the keys roll
 * @param levelOut         the view levels out by itself when nothing is steered
 * @param mountTurnSpeed   free camera: how fast mounts turn, in percent of the normal turning speed of the character
 */
public record MotionConfig(boolean elytraFlight, int rollSensitivity, int pitchSensitivity, int yawSensitivity, int smoothing,
                           int banking, boolean invertPitch, boolean swapRollAndYaw, boolean levelOut, int mountTurnSpeed) {
    public static final int MIN_SENSITIVITY = 10;
    public static final int MAX_SENSITIVITY = 300;

    /** Mounts: 50 % is about a quarter of the remaining turn per tick, like the reference. */
    public static final MotionConfig DEFAULTS = new MotionConfig(true, 100, 100, 100, 50, 50, false, false, false, 50);

    public static final MapCodec<MotionConfig> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "elytraFlight", DEFAULTS.elytraFlight()).forGetter(MotionConfig::elytraFlight),
            ConfigField.of(Codec.intRange(MIN_SENSITIVITY, MAX_SENSITIVITY), "rollSensitivity", DEFAULTS.rollSensitivity()).forGetter(MotionConfig::rollSensitivity),
            ConfigField.of(Codec.intRange(MIN_SENSITIVITY, MAX_SENSITIVITY), "pitchSensitivity", DEFAULTS.pitchSensitivity()).forGetter(MotionConfig::pitchSensitivity),
            ConfigField.of(Codec.intRange(MIN_SENSITIVITY, MAX_SENSITIVITY), "yawSensitivity", DEFAULTS.yawSensitivity()).forGetter(MotionConfig::yawSensitivity),
            ConfigField.of(Codec.intRange(0, 100), "smoothing", DEFAULTS.smoothing()).forGetter(MotionConfig::smoothing),
            ConfigField.of(Codec.intRange(0, 100), "banking", DEFAULTS.banking()).forGetter(MotionConfig::banking),
            ConfigField.of(Codec.BOOL, "invertPitch", DEFAULTS.invertPitch()).forGetter(MotionConfig::invertPitch),
            ConfigField.of(Codec.BOOL, "swapRollAndYaw", DEFAULTS.swapRollAndYaw()).forGetter(MotionConfig::swapRollAndYaw),
            ConfigField.of(Codec.BOOL, "levelOut", DEFAULTS.levelOut()).forGetter(MotionConfig::levelOut),
            ConfigField.of(Codec.intRange(PerspectiveConfig.MIN_TURN_SPEED, PerspectiveConfig.MAX_TURN_SPEED), "mountTurnSpeed", DEFAULTS.mountTurnSpeed()).forGetter(MotionConfig::mountTurnSpeed)
    ).apply(instance, MotionConfig::new));

    /** Changed copy. */
    public MotionConfig with(Consumer<Builder> change) {
        Builder builder = new Builder(this);
        change.accept(builder);
        return new MotionConfig(builder.elytraFlight, builder.rollSensitivity, builder.pitchSensitivity, builder.yawSensitivity,
                builder.smoothing, builder.banking, builder.invertPitch, builder.swapRollAndYaw, builder.levelOut,
                builder.mountTurnSpeed);
    }

    /** Mutable copy for changing single fields. */
    public static final class Builder {
        public boolean elytraFlight;
        public int rollSensitivity;
        public int pitchSensitivity;
        public int yawSensitivity;
        public int smoothing;
        public int banking;
        public boolean invertPitch;
        public boolean swapRollAndYaw;
        public boolean levelOut;
        public int mountTurnSpeed;

        private Builder(MotionConfig c) {
            elytraFlight = c.elytraFlight;
            rollSensitivity = c.rollSensitivity;
            pitchSensitivity = c.pitchSensitivity;
            yawSensitivity = c.yawSensitivity;
            smoothing = c.smoothing;
            banking = c.banking;
            invertPitch = c.invertPitch;
            swapRollAndYaw = c.swapRollAndYaw;
            levelOut = c.levelOut;
            mountTurnSpeed = c.mountTurnSpeed;
        }
    }
}
