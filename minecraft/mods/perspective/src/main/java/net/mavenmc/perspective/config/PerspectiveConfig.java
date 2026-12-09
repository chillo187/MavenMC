package net.mavenmc.perspective.config;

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
 * @param shoulder         the shoulder view is part of the F5 cycle
 * @param showName         the name of the view appears on every change
 * @param rememberView     the game starts in the last used view
 * @param side             shoulder the camera looks over (key U)
 * @param distance         shoulder view: distance behind the player
 * @param sideways         shoulder view: distance beside the player
 * @param height           shoulder view: height above the eyes
 * @param lastView         last used view (not shown in the settings)
 */
public record PerspectiveConfig(boolean thirdPerson, boolean thirdPersonFront, boolean shoulder, boolean showName,
                                boolean rememberView, Side side, int distance, int sideways, int height, View lastView) {
    public static final String MOD_ID = "true_perspective";
    public static final int MIN_DISTANCE = 100;
    public static final int MAX_DISTANCE = 800;
    public static final int MAX_SIDEWAYS = 200;
    public static final int MAX_HEIGHT = 100;

    /** Shoulder offsets like the reference: 4 blocks back, 0.75 blocks to the side. */
    public static final PerspectiveConfig DEFAULTS = new PerspectiveConfig(true, true, true, true, true, Side.RIGHT,
            400, 75, 0, View.FIRST_PERSON);

    public static final Codec<PerspectiveConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "thirdPerson", DEFAULTS.thirdPerson()).forGetter(PerspectiveConfig::thirdPerson),
            ConfigField.of(Codec.BOOL, "thirdPersonFront", DEFAULTS.thirdPersonFront()).forGetter(PerspectiveConfig::thirdPersonFront),
            ConfigField.of(Codec.BOOL, "shoulder", DEFAULTS.shoulder()).forGetter(PerspectiveConfig::shoulder),
            ConfigField.of(Codec.BOOL, "showName", DEFAULTS.showName()).forGetter(PerspectiveConfig::showName),
            ConfigField.of(Codec.BOOL, "rememberView", DEFAULTS.rememberView()).forGetter(PerspectiveConfig::rememberView),
            ConfigField.of(ConfigField.enumCodec(Side.class), "side", DEFAULTS.side()).forGetter(PerspectiveConfig::side),
            ConfigField.of(Codec.intRange(MIN_DISTANCE, MAX_DISTANCE), "distance", DEFAULTS.distance()).forGetter(PerspectiveConfig::distance),
            ConfigField.of(Codec.intRange(0, MAX_SIDEWAYS), "sideways", DEFAULTS.sideways()).forGetter(PerspectiveConfig::sideways),
            ConfigField.of(Codec.intRange(-MAX_HEIGHT, MAX_HEIGHT), "height", DEFAULTS.height()).forGetter(PerspectiveConfig::height),
            ConfigField.of(ConfigField.enumCodec(View.class), "lastView", DEFAULTS.lastView()).forGetter(PerspectiveConfig::lastView)
    ).apply(instance, PerspectiveConfig::new));

    public static final ConfigSpec<PerspectiveConfig> SPEC = new ConfigSpec<>(MOD_ID, 1, CODEC, DEFAULTS, List.of());

    public static final SettingsSchema<PerspectiveConfig> SETTINGS = SettingsSchema.builder(PerspectiveConfig.class)
            .category("views")
            .toggle("thirdPerson", PerspectiveConfig::thirdPerson, (c, v) -> c.with(b -> b.thirdPerson = v))
            .toggle("thirdPersonFront", PerspectiveConfig::thirdPersonFront, (c, v) -> c.with(b -> b.thirdPersonFront = v))
            .toggle("shoulder", PerspectiveConfig::shoulder, (c, v) -> c.with(b -> b.shoulder = v))
            .toggle("showName", PerspectiveConfig::showName, (c, v) -> c.with(b -> b.showName = v))
            .toggle("rememberView", PerspectiveConfig::rememberView, (c, v) -> c.with(b -> b.rememberView = v))
            .category("shoulder")
            .choice("side", Side.class, PerspectiveConfig::side, (c, v) -> c.with(b -> b.side = v))
            .intRange("distance", MIN_DISTANCE, MAX_DISTANCE, PerspectiveConfig::distance, (c, v) -> c.with(b -> b.distance = v))
            .intRange("sideways", 0, MAX_SIDEWAYS, PerspectiveConfig::sideways, (c, v) -> c.with(b -> b.sideways = v))
            .intRange("height", -MAX_HEIGHT, MAX_HEIGHT, PerspectiveConfig::height, (c, v) -> c.with(b -> b.height = v))
            .build();

    /** Whether {@code view} is part of the F5 cycle. */
    public boolean enabled(View view) {
        return switch (view) {
            case FIRST_PERSON -> true;
            case THIRD_PERSON -> thirdPerson;
            case THIRD_PERSON_FRONT -> thirdPersonFront;
            case SHOULDER -> shoulder;
        };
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
        public boolean shoulder;
        public boolean showName;
        public boolean rememberView;
        public Side side;
        public int distance;
        public int sideways;
        public int height;
        public View lastView;

        private Builder(PerspectiveConfig c) {
            thirdPerson = c.thirdPerson;
            thirdPersonFront = c.thirdPersonFront;
            shoulder = c.shoulder;
            showName = c.showName;
            rememberView = c.rememberView;
            side = c.side;
            distance = c.distance;
            sideways = c.sideways;
            height = c.height;
            lastView = c.lastView;
        }

        private PerspectiveConfig build() {
            return new PerspectiveConfig(thirdPerson, thirdPersonFront, shoulder, showName, rememberView, side, distance,
                    sideways, height, lastView);
        }
    }
}
