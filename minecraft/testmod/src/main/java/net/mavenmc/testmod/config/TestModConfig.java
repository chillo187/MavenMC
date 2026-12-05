package net.mavenmc.testmod.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;
import net.mavenmc.testmod.TestMod;
import net.minecraft.ChatFormatting;

/**
 * Server-authoritative config of the test mod, stored in {@code config/true_testmod.json}. Uses every
 * setting kind of the True settings screen.
 *
 * @param welcomeMessageEnabled whether joining players get a welcome message
 * @param welcomeMessage        the message text (1 to 256 characters)
 * @param welcomeColor          colour of the message
 * @param requestIntervalTicks  minimum ticks between two server info requests of one player (read at startup)
 */
public record TestModConfig(boolean welcomeMessageEnabled, String welcomeMessage, WelcomeColor welcomeColor,
                            int requestIntervalTicks) {
    public enum WelcomeColor {
        WHITE(ChatFormatting.WHITE), GOLD(ChatFormatting.GOLD), AQUA(ChatFormatting.AQUA), GREEN(ChatFormatting.GREEN);

        private final ChatFormatting formatting;

        WelcomeColor(ChatFormatting formatting) {
            this.formatting = formatting;
        }

        public ChatFormatting formatting() {
            return formatting;
        }
    }

    public static final TestModConfig DEFAULTS = new TestModConfig(true, "Welcome! MavenMC test mod is active.",
            WelcomeColor.WHITE, 20);

    private static final Codec<String> MESSAGE_CODEC = Codec.STRING.validate(text ->
            !text.isEmpty() && text.length() <= 256
                    ? DataResult.success(text)
                    : DataResult.error(() -> "welcomeMessage must be 1 to 256 characters long"));

    public static final Codec<TestModConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "welcomeMessageEnabled", DEFAULTS.welcomeMessageEnabled())
                    .forGetter(TestModConfig::welcomeMessageEnabled),
            ConfigField.of(MESSAGE_CODEC, "welcomeMessage", DEFAULTS.welcomeMessage())
                    .forGetter(TestModConfig::welcomeMessage),
            ConfigField.of(ConfigField.enumCodec(WelcomeColor.class), "welcomeColor", DEFAULTS.welcomeColor())
                    .forGetter(TestModConfig::welcomeColor),
            ConfigField.of(Codec.intRange(1, 200), "requestIntervalTicks", DEFAULTS.requestIntervalTicks())
                    .forGetter(TestModConfig::requestIntervalTicks)
    ).apply(instance, TestModConfig::new));

    public static final ConfigSpec<TestModConfig> SPEC = ConfigSpec.of(TestMod.MOD_ID, CODEC, DEFAULTS);

    public static final SettingsSchema<TestModConfig> SETTINGS = SettingsSchema.builder(TestModConfig.class)
            .category("welcome")
            .toggle("welcomeMessageEnabled", TestModConfig::welcomeMessageEnabled,
                    (c, v) -> new TestModConfig(v, c.welcomeMessage, c.welcomeColor, c.requestIntervalTicks))
            .text("welcomeMessage", 256, TestModConfig::welcomeMessage,
                    (c, v) -> new TestModConfig(c.welcomeMessageEnabled, v, c.welcomeColor, c.requestIntervalTicks))
            .choice("welcomeColor", WelcomeColor.class, TestModConfig::welcomeColor,
                    (c, v) -> new TestModConfig(c.welcomeMessageEnabled, c.welcomeMessage, v, c.requestIntervalTicks))
            .category("network")
            .intRange("requestIntervalTicks", 1, 200, TestModConfig::requestIntervalTicks,
                    (c, v) -> new TestModConfig(c.welcomeMessageEnabled, c.welcomeMessage, c.welcomeColor, v))
            .restartRequired()
            .build();
}
