package net.mavenmc.enchanting.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;

/**
 * Settings of True Enchanting, stored in {@code config/true_enchanting.json}. Each package adds its own
 * settings; E1 has the description settings (client, spec 3.1).
 *
 * @param bookDescriptions when enchanted books show the description of each enchantment
 * @param gearDescriptions when weapons, tools and armour show the description of each enchantment
 * @param showMaxLevel     "(max. V)" after the name whenever descriptions are shown
 * @param shiftHint        one grey hint line when descriptions wait for the Shift key
 */
public record EnchantingConfig(DescriptionMode bookDescriptions, DescriptionMode gearDescriptions, boolean showMaxLevel, boolean shiftHint) {
    public static final String MOD_ID = "true_enchanting";
    public static final EnchantingConfig DEFAULTS = new EnchantingConfig(DescriptionMode.ALWAYS, DescriptionMode.SHIFT, true, true);

    public static final Codec<EnchantingConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ConfigField.of(ConfigField.enumCodec(DescriptionMode.class), "bookDescriptions", DEFAULTS.bookDescriptions()).forGetter(EnchantingConfig::bookDescriptions),
            ConfigField.of(ConfigField.enumCodec(DescriptionMode.class), "gearDescriptions", DEFAULTS.gearDescriptions()).forGetter(EnchantingConfig::gearDescriptions),
            ConfigField.of(Codec.BOOL, "showMaxLevel", DEFAULTS.showMaxLevel()).forGetter(EnchantingConfig::showMaxLevel),
            ConfigField.of(Codec.BOOL, "shiftHint", DEFAULTS.shiftHint()).forGetter(EnchantingConfig::shiftHint)
    ).apply(instance, EnchantingConfig::new));

    public static final ConfigSpec<EnchantingConfig> SPEC = ConfigSpec.of(MOD_ID, CODEC, DEFAULTS);

    public static final SettingsSchema<EnchantingConfig> SETTINGS = SettingsSchema.builder(EnchantingConfig.class)
            .category("tooltip")
            .choice("bookDescriptions", DescriptionMode.class, EnchantingConfig::bookDescriptions, EnchantingConfig::withBookDescriptions)
            .choice("gearDescriptions", DescriptionMode.class, EnchantingConfig::gearDescriptions, EnchantingConfig::withGearDescriptions)
            .toggle("showMaxLevel", EnchantingConfig::showMaxLevel, EnchantingConfig::withShowMaxLevel)
            .toggle("shiftHint", EnchantingConfig::shiftHint, EnchantingConfig::withShiftHint)
            .build();

    public EnchantingConfig withBookDescriptions(DescriptionMode value) {
        return new EnchantingConfig(value, gearDescriptions, showMaxLevel, shiftHint);
    }

    public EnchantingConfig withGearDescriptions(DescriptionMode value) {
        return new EnchantingConfig(bookDescriptions, value, showMaxLevel, shiftHint);
    }

    public EnchantingConfig withShowMaxLevel(boolean value) {
        return new EnchantingConfig(bookDescriptions, gearDescriptions, value, shiftHint);
    }

    public EnchantingConfig withShiftHint(boolean value) {
        return new EnchantingConfig(bookDescriptions, gearDescriptions, showMaxLevel, value);
    }

    /** The description mode for an enchanted book ({@code stored enchantments}) or for equipment. */
    public DescriptionMode descriptionsFor(boolean book) {
        return book ? bookDescriptions : gearDescriptions;
    }
}
