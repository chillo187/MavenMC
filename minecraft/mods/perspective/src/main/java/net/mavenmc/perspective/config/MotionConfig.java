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
 * @param mountSteering    W rides forward, A and D turn the mount, the rider looks around freely
 * @param mountSteerSpeed  how fast A and D turn the mount, percent
 * @param mountWalk        mounts walk and only run at full speed while the sprint key is held
 * @param ghastLook        a happy ghast climbs and sinks with the look instead of keeping its height
 * @param ghastSpeed       speed of a ridden happy ghast, percent of vanilla
 * @param ghastBoost       speed with the sprint key, percent of the normal speed
 * @param ghastGlide       a happy ghast speeds up and stops slowly like in vanilla
 */
public record MotionConfig(boolean elytraFlight, int rollSensitivity, int pitchSensitivity, int yawSensitivity, int smoothing,
                           int banking, boolean invertPitch, boolean swapRollAndYaw, boolean levelOut, boolean mountSteering,
                           int mountSteerSpeed, boolean mountWalk, boolean ghastLook, int ghastSpeed, int ghastBoost, boolean ghastGlide) {
    public static final int MIN_SENSITIVITY = 10;
    public static final int MAX_SENSITIVITY = 300;
    public static final int MIN_GHAST_SPEED = 50;
    public static final int MAX_GHAST_SPEED = 300;
    public static final int MIN_GHAST_BOOST = 100;
    public static final int MAX_GHAST_BOOST = 300;

    public static final MotionConfig DEFAULTS = new MotionConfig(true, 100, 100, 100, 50, 50, false, false, false, true, 100,
            false, false, 100, 200, false);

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
            ConfigField.of(Codec.BOOL, "mountSteering", DEFAULTS.mountSteering()).forGetter(MotionConfig::mountSteering),
            ConfigField.of(Codec.intRange(PerspectiveConfig.MIN_TURN_SPEED, PerspectiveConfig.MAX_TURN_SPEED), "mountSteerSpeed", DEFAULTS.mountSteerSpeed()).forGetter(MotionConfig::mountSteerSpeed),
            ConfigField.of(Codec.BOOL, "mountWalk", DEFAULTS.mountWalk()).forGetter(MotionConfig::mountWalk),
            ConfigField.of(Codec.BOOL, "ghastLook", DEFAULTS.ghastLook()).forGetter(MotionConfig::ghastLook),
            ConfigField.of(Codec.intRange(MIN_GHAST_SPEED, MAX_GHAST_SPEED), "ghastSpeed", DEFAULTS.ghastSpeed()).forGetter(MotionConfig::ghastSpeed),
            ConfigField.of(Codec.intRange(MIN_GHAST_BOOST, MAX_GHAST_BOOST), "ghastBoost", DEFAULTS.ghastBoost()).forGetter(MotionConfig::ghastBoost),
            ConfigField.of(Codec.BOOL, "ghastGlide", DEFAULTS.ghastGlide()).forGetter(MotionConfig::ghastGlide)
    ).apply(instance, MotionConfig::new));

    /** Changed copy. */
    public MotionConfig with(Consumer<Builder> change) {
        Builder builder = new Builder(this);
        change.accept(builder);
        return new MotionConfig(builder.elytraFlight, builder.rollSensitivity, builder.pitchSensitivity, builder.yawSensitivity,
                builder.smoothing, builder.banking, builder.invertPitch, builder.swapRollAndYaw, builder.levelOut,
                builder.mountSteering, builder.mountSteerSpeed, builder.mountWalk,
                builder.ghastLook, builder.ghastSpeed, builder.ghastBoost, builder.ghastGlide);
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
        public boolean mountSteering;
        public int mountSteerSpeed;
        public boolean mountWalk;
        public boolean ghastLook;
        public int ghastSpeed;
        public int ghastBoost;
        public boolean ghastGlide;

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
            mountSteering = c.mountSteering;
            mountSteerSpeed = c.mountSteerSpeed;
            mountWalk = c.mountWalk;
            ghastLook = c.ghastLook;
            ghastSpeed = c.ghastSpeed;
            ghastBoost = c.ghastBoost;
            ghastGlide = c.ghastGlide;
        }
    }
}
