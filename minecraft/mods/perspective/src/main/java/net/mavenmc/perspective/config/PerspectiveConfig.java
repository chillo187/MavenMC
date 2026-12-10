package net.mavenmc.perspective.config;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.function.Consumer;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;
import net.mavenmc.perspective.view.Side;
import net.mavenmc.perspective.view.View;

/**
 * Client settings of True Perspective, stored in {@code config/true_perspective.json}. Distances are in centimetres
 * (100 = 1 block).
 *
 * @param thirdPerson      the vanilla view from behind is part of the F5 cycle
 * @param thirdPersonFront the vanilla view from the front is part of the F5 cycle
 * @param free             the free camera is part of the F5 cycle
 * @param shoulder         the shoulder view is part of the F5 cycle
 * @param showName         the name of the view appears on every change
 * @param rememberView     the game starts in the last used view
 * @param side             shoulder the camera looks over (key U)
 * @param distance         shoulder view: distance behind the player
 * @param sideways         shoulder view: distance beside the player
 * @param height           shoulder view: height above the eyes
 * @param freeDistance     free camera: distance behind the player
 * @param turnSpeed        free camera: how fast the character turns into the walking direction, in percent
 * @param fade             the own character becomes semi-transparent when the camera is near
 * @param fadeStrength     transparency in percent when the camera is very near
 * @param fadeDistance     distance from the camera at which it begins
 * @param lastView         last used view (not shown in the settings)
 * @param motion           elytra flight and mounts
 */
public record PerspectiveConfig(boolean thirdPerson, boolean thirdPersonFront, boolean free, boolean shoulder, boolean showName,
                                boolean rememberView, Side side, int distance, int sideways, int height,
                                int freeDistance, int turnSpeed, boolean fade, int fadeStrength, int fadeDistance,
                                View lastView, MotionConfig motion) {
    public static final String MOD_ID = "true_perspective";
    public static final int MIN_DISTANCE = 100;
    public static final int MAX_DISTANCE = 800;
    public static final int MAX_SIDEWAYS = 200;
    public static final int MAX_HEIGHT = 100;

    public static final int MIN_TURN_SPEED = 25;
    public static final int MAX_TURN_SPEED = 300;
    public static final int MIN_FADE_STRENGTH = 10;
    public static final int MAX_FADE_STRENGTH = 90;
    public static final int MIN_FADE_DISTANCE = 50;
    public static final int MAX_FADE_DISTANCE = 400;

    /** Shoulder offsets like the reference: 4 blocks back, 0.75 blocks to the side. */
    public static final PerspectiveConfig DEFAULTS = new PerspectiveConfig(true, true, true, true, true, true, Side.RIGHT,
            400, 75, 0, 400, 100, true, 50, 200, View.FIRST_PERSON, MotionConfig.DEFAULTS);

    public static final Codec<PerspectiveConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "thirdPerson", DEFAULTS.thirdPerson()).forGetter(PerspectiveConfig::thirdPerson),
            ConfigField.of(Codec.BOOL, "thirdPersonFront", DEFAULTS.thirdPersonFront()).forGetter(PerspectiveConfig::thirdPersonFront),
            ConfigField.of(Codec.BOOL, "free", DEFAULTS.free()).forGetter(PerspectiveConfig::free),
            ConfigField.of(Codec.BOOL, "shoulder", DEFAULTS.shoulder()).forGetter(PerspectiveConfig::shoulder),
            ConfigField.of(Codec.BOOL, "showName", DEFAULTS.showName()).forGetter(PerspectiveConfig::showName),
            ConfigField.of(Codec.BOOL, "rememberView", DEFAULTS.rememberView()).forGetter(PerspectiveConfig::rememberView),
            ConfigField.of(ConfigField.enumCodec(Side.class), "side", DEFAULTS.side()).forGetter(PerspectiveConfig::side),
            ConfigField.of(Codec.intRange(MIN_DISTANCE, MAX_DISTANCE), "distance", DEFAULTS.distance()).forGetter(PerspectiveConfig::distance),
            ConfigField.of(Codec.intRange(0, MAX_SIDEWAYS), "sideways", DEFAULTS.sideways()).forGetter(PerspectiveConfig::sideways),
            ConfigField.of(Codec.intRange(-MAX_HEIGHT, MAX_HEIGHT), "height", DEFAULTS.height()).forGetter(PerspectiveConfig::height),
            ConfigField.of(Codec.intRange(MIN_DISTANCE, MAX_DISTANCE), "freeDistance", DEFAULTS.freeDistance()).forGetter(PerspectiveConfig::freeDistance),
            ConfigField.of(Codec.intRange(MIN_TURN_SPEED, MAX_TURN_SPEED), "turnSpeed", DEFAULTS.turnSpeed()).forGetter(PerspectiveConfig::turnSpeed),
            ConfigField.of(Codec.BOOL, "fade", DEFAULTS.fade()).forGetter(PerspectiveConfig::fade),
            ConfigField.of(Codec.intRange(MIN_FADE_STRENGTH, MAX_FADE_STRENGTH), "fadeStrength", DEFAULTS.fadeStrength()).forGetter(PerspectiveConfig::fadeStrength),
            ConfigField.of(Codec.intRange(MIN_FADE_DISTANCE, MAX_FADE_DISTANCE), "fadeDistance", DEFAULTS.fadeDistance()).forGetter(PerspectiveConfig::fadeDistance),
            // A record codec takes 16 fields at most, so the last one carries two parts; the file stays flat.
            Codec.mapPair(ConfigField.of(ConfigField.enumCodec(View.class), "lastView", DEFAULTS.lastView()), MotionConfig.CODEC)
                    .forGetter(c -> Pair.of(c.lastView(), c.motion()))
    ).apply(instance, (thirdPerson, thirdPersonFront, free, shoulder, showName, rememberView, side, distance, sideways, height,
                       freeDistance, turnSpeed, fade, fadeStrength, fadeDistance, rest) -> new PerspectiveConfig(thirdPerson,
            thirdPersonFront, free, shoulder, showName, rememberView, side, distance, sideways, height, freeDistance, turnSpeed,
            fade, fadeStrength, fadeDistance, rest.getFirst(), rest.getSecond())));

    public static final ConfigSpec<PerspectiveConfig> SPEC = new ConfigSpec<>(MOD_ID, 1, CODEC, DEFAULTS, List.of());

    public static final SettingsSchema<PerspectiveConfig> SETTINGS = SettingsSchema.builder(PerspectiveConfig.class)
            .category("views")
            .toggle("thirdPerson", PerspectiveConfig::thirdPerson, (c, v) -> c.with(b -> b.thirdPerson = v))
            .toggle("thirdPersonFront", PerspectiveConfig::thirdPersonFront, (c, v) -> c.with(b -> b.thirdPersonFront = v))
            .toggle("free", PerspectiveConfig::free, (c, v) -> c.with(b -> b.free = v))
            .toggle("shoulder", PerspectiveConfig::shoulder, (c, v) -> c.with(b -> b.shoulder = v))
            .toggle("showName", PerspectiveConfig::showName, (c, v) -> c.with(b -> b.showName = v))
            .toggle("rememberView", PerspectiveConfig::rememberView, (c, v) -> c.with(b -> b.rememberView = v))
            .category("free")
            .intRange("freeDistance", MIN_DISTANCE, MAX_DISTANCE, PerspectiveConfig::freeDistance, (c, v) -> c.with(b -> b.freeDistance = v))
            .intRange("turnSpeed", MIN_TURN_SPEED, MAX_TURN_SPEED, PerspectiveConfig::turnSpeed, (c, v) -> c.with(b -> b.turnSpeed = v))
            .category("shoulder")
            .choice("side", Side.class, PerspectiveConfig::side, (c, v) -> c.with(b -> b.side = v))
            .intRange("distance", MIN_DISTANCE, MAX_DISTANCE, PerspectiveConfig::distance, (c, v) -> c.with(b -> b.distance = v))
            .intRange("sideways", 0, MAX_SIDEWAYS, PerspectiveConfig::sideways, (c, v) -> c.with(b -> b.sideways = v))
            .intRange("height", -MAX_HEIGHT, MAX_HEIGHT, PerspectiveConfig::height, (c, v) -> c.with(b -> b.height = v))
            .category("mounts")
            .toggle("mountSteering", c -> c.motion().mountSteering(), (c, v) -> c.withMotion(b -> b.mountSteering = v))
            .intRange("mountSteerSpeed", MIN_TURN_SPEED, MAX_TURN_SPEED, c -> c.motion().mountSteerSpeed(), (c, v) -> c.withMotion(b -> b.mountSteerSpeed = v))
            .toggle("mountWalk", c -> c.motion().mountWalk(), (c, v) -> c.withMotion(b -> b.mountWalk = v))
            .intRange("ghastSpeed", MotionConfig.MIN_GHAST_SPEED, MotionConfig.MAX_GHAST_SPEED, c -> c.motion().ghastSpeed(), (c, v) -> c.withMotion(b -> b.ghastSpeed = v))
            .intRange("ghastBoost", MotionConfig.MIN_GHAST_BOOST, MotionConfig.MAX_GHAST_BOOST, c -> c.motion().ghastBoost(), (c, v) -> c.withMotion(b -> b.ghastBoost = v))
            .toggle("ghastLook", c -> c.motion().ghastLook(), (c, v) -> c.withMotion(b -> b.ghastLook = v))
            .toggle("ghastGlide", c -> c.motion().ghastGlide(), (c, v) -> c.withMotion(b -> b.ghastGlide = v))
            .category("flight")
            .toggle("elytraFlight", c -> c.motion().elytraFlight(), (c, v) -> c.withMotion(b -> b.elytraFlight = v))
            .intRange("rollSensitivity", MotionConfig.MIN_SENSITIVITY, MotionConfig.MAX_SENSITIVITY, c -> c.motion().rollSensitivity(), (c, v) -> c.withMotion(b -> b.rollSensitivity = v))
            .intRange("pitchSensitivity", MotionConfig.MIN_SENSITIVITY, MotionConfig.MAX_SENSITIVITY, c -> c.motion().pitchSensitivity(), (c, v) -> c.withMotion(b -> b.pitchSensitivity = v))
            .intRange("yawSensitivity", MotionConfig.MIN_SENSITIVITY, MotionConfig.MAX_SENSITIVITY, c -> c.motion().yawSensitivity(), (c, v) -> c.withMotion(b -> b.yawSensitivity = v))
            .intRange("smoothing", 0, 100, c -> c.motion().smoothing(), (c, v) -> c.withMotion(b -> b.smoothing = v))
            .intRange("banking", 0, 100, c -> c.motion().banking(), (c, v) -> c.withMotion(b -> b.banking = v))
            .toggle("invertPitch", c -> c.motion().invertPitch(), (c, v) -> c.withMotion(b -> b.invertPitch = v))
            .toggle("swapRollAndYaw", c -> c.motion().swapRollAndYaw(), (c, v) -> c.withMotion(b -> b.swapRollAndYaw = v))
            .toggle("levelOut", c -> c.motion().levelOut(), (c, v) -> c.withMotion(b -> b.levelOut = v))
            .category("fade")
            .toggle("fade", PerspectiveConfig::fade, (c, v) -> c.with(b -> b.fade = v))
            .intRange("fadeStrength", MIN_FADE_STRENGTH, MAX_FADE_STRENGTH, PerspectiveConfig::fadeStrength, (c, v) -> c.with(b -> b.fadeStrength = v))
            .intRange("fadeDistance", MIN_FADE_DISTANCE, MAX_FADE_DISTANCE, PerspectiveConfig::fadeDistance, (c, v) -> c.with(b -> b.fadeDistance = v))
            .build();

    /** Whether {@code view} is part of the F5 cycle. */
    public boolean enabled(View view) {
        return switch (view) {
            case FIRST_PERSON -> true;
            case THIRD_PERSON -> thirdPerson;
            case THIRD_PERSON_FRONT -> thirdPersonFront;
            case FREE -> free;
            case SHOULDER -> shoulder;
        };
    }

    /** Changed copy of the settings for elytra flight and mounts. */
    public PerspectiveConfig withMotion(Consumer<MotionConfig.Builder> change) {
        return with(b -> b.motion = motion.with(change));
    }

    /** Changed copy. */
    public PerspectiveConfig with(Consumer<Builder> change) {
        Builder builder = new Builder(this);
        change.accept(builder);
        return builder.build();
    }

    /** Mutable copy for changing single fields. */
    public static final class Builder {
        public boolean thirdPerson;
        public boolean thirdPersonFront;
        public boolean free;
        public boolean shoulder;
        public boolean showName;
        public boolean rememberView;
        public Side side;
        public int distance;
        public int sideways;
        public int height;
        public int freeDistance;
        public int turnSpeed;
        public boolean fade;
        public int fadeStrength;
        public int fadeDistance;
        public View lastView;
        public MotionConfig motion;

        private Builder(PerspectiveConfig c) {
            thirdPerson = c.thirdPerson;
            thirdPersonFront = c.thirdPersonFront;
            free = c.free;
            shoulder = c.shoulder;
            showName = c.showName;
            rememberView = c.rememberView;
            side = c.side;
            distance = c.distance;
            sideways = c.sideways;
            height = c.height;
            freeDistance = c.freeDistance;
            turnSpeed = c.turnSpeed;
            fade = c.fade;
            fadeStrength = c.fadeStrength;
            fadeDistance = c.fadeDistance;
            lastView = c.lastView;
            motion = c.motion;
        }

        private PerspectiveConfig build() {
            return new PerspectiveConfig(thirdPerson, thirdPersonFront, free, shoulder, showName, rememberView, side,
                    distance, sideways, height, freeDistance, turnSpeed, fade, fadeStrength, fadeDistance, lastView,
                    motion);
        }
    }
}
