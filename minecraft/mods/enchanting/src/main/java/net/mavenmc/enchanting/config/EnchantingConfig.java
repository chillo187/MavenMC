package net.mavenmc.enchanting.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;

/**
 * Settings of True Enchanting, stored in {@code config/true_enchanting.json}. Each package adds its own
 * settings. On a dedicated server the server's file decides the server settings for everyone.
 *
 * @param bookDescriptions  client: when enchanted books show the description of each enchantment
 * @param gearDescriptions  client: when weapons, tools and armour show the description of each enchantment
 * @param shiftHint         client: one grey hint line when descriptions wait for the Shift key
 * @param tableDescriptions client: the enchanting table hint shows the description of the hinted enchantment
 * @param rerollEnabled     server: clicking the book in the enchanting table rerolls the offers
 * @param rerollLapis       server: lapis lazuli one reroll costs
 * @param rerollXp          server: experience points one reroll costs (points, not levels)
 * @param itemsStay         server: item and lapis stay in the enchanting table after closing it
 */
public record EnchantingConfig(DescriptionMode bookDescriptions, DescriptionMode gearDescriptions, boolean shiftHint,
                               boolean tableDescriptions, boolean rerollEnabled, int rerollLapis, int rerollXp,
                               boolean itemsStay) {
    public static final String MOD_ID = "true_enchanting";
    public static final EnchantingConfig DEFAULTS = new EnchantingConfig(DescriptionMode.ALWAYS, DescriptionMode.SHIFT, true,
            true, true, 1, 5, true);

    public static final Codec<EnchantingConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ConfigField.of(ConfigField.enumCodec(DescriptionMode.class), "bookDescriptions", DEFAULTS.bookDescriptions()).forGetter(EnchantingConfig::bookDescriptions),
            ConfigField.of(ConfigField.enumCodec(DescriptionMode.class), "gearDescriptions", DEFAULTS.gearDescriptions()).forGetter(EnchantingConfig::gearDescriptions),
            ConfigField.of(Codec.BOOL, "shiftHint", DEFAULTS.shiftHint()).forGetter(EnchantingConfig::shiftHint),
            ConfigField.of(Codec.BOOL, "tableDescriptions", DEFAULTS.tableDescriptions()).forGetter(EnchantingConfig::tableDescriptions),
            ConfigField.of(Codec.BOOL, "rerollEnabled", DEFAULTS.rerollEnabled()).forGetter(EnchantingConfig::rerollEnabled),
            ConfigField.of(Codec.intRange(0, 3), "rerollLapis", DEFAULTS.rerollLapis()).forGetter(EnchantingConfig::rerollLapis),
            ConfigField.of(Codec.intRange(0, 100), "rerollXp", DEFAULTS.rerollXp()).forGetter(EnchantingConfig::rerollXp),
            ConfigField.of(Codec.BOOL, "itemsStay", DEFAULTS.itemsStay()).forGetter(EnchantingConfig::itemsStay)
    ).apply(instance, EnchantingConfig::new));

    public static final ConfigSpec<EnchantingConfig> SPEC = ConfigSpec.of(MOD_ID, CODEC, DEFAULTS);

    public static final SettingsSchema<EnchantingConfig> SETTINGS = SettingsSchema.builder(EnchantingConfig.class)
            .category("tooltip")
            .choice("bookDescriptions", DescriptionMode.class, EnchantingConfig::bookDescriptions, EnchantingConfig::withBookDescriptions)
            .choice("gearDescriptions", DescriptionMode.class, EnchantingConfig::gearDescriptions, EnchantingConfig::withGearDescriptions)
            .toggle("shiftHint", EnchantingConfig::shiftHint, EnchantingConfig::withShiftHint)
            .toggle("tableDescriptions", EnchantingConfig::tableDescriptions, EnchantingConfig::withTableDescriptions)
            .category("table")
            .toggle("rerollEnabled", EnchantingConfig::rerollEnabled, EnchantingConfig::withRerollEnabled)
            .intRange("rerollLapis", 0, 3, EnchantingConfig::rerollLapis, EnchantingConfig::withRerollLapis)
            .intRange("rerollXp", 0, 100, EnchantingConfig::rerollXp, EnchantingConfig::withRerollXp)
            .toggle("itemsStay", EnchantingConfig::itemsStay, EnchantingConfig::withItemsStay)
            .build();

    public EnchantingConfig withBookDescriptions(DescriptionMode value) {
        return new EnchantingConfig(value, gearDescriptions, shiftHint, tableDescriptions, rerollEnabled, rerollLapis, rerollXp, itemsStay);
    }

    public EnchantingConfig withGearDescriptions(DescriptionMode value) {
        return new EnchantingConfig(bookDescriptions, value, shiftHint, tableDescriptions, rerollEnabled, rerollLapis, rerollXp, itemsStay);
    }

    public EnchantingConfig withShiftHint(boolean value) {
        return new EnchantingConfig(bookDescriptions, gearDescriptions, value, tableDescriptions, rerollEnabled, rerollLapis, rerollXp, itemsStay);
    }

    public EnchantingConfig withTableDescriptions(boolean value) {
        return new EnchantingConfig(bookDescriptions, gearDescriptions, shiftHint, value, rerollEnabled, rerollLapis, rerollXp, itemsStay);
    }

    public EnchantingConfig withRerollEnabled(boolean value) {
        return new EnchantingConfig(bookDescriptions, gearDescriptions, shiftHint, tableDescriptions, value, rerollLapis, rerollXp, itemsStay);
    }

    public EnchantingConfig withRerollLapis(int value) {
        return new EnchantingConfig(bookDescriptions, gearDescriptions, shiftHint, tableDescriptions, rerollEnabled, value, rerollXp, itemsStay);
    }

    public EnchantingConfig withRerollXp(int value) {
        return new EnchantingConfig(bookDescriptions, gearDescriptions, shiftHint, tableDescriptions, rerollEnabled, rerollLapis, value, itemsStay);
    }

    public EnchantingConfig withItemsStay(boolean value) {
        return new EnchantingConfig(bookDescriptions, gearDescriptions, shiftHint, tableDescriptions, rerollEnabled, rerollLapis, rerollXp, value);
    }

    /** The description mode for an enchanted book ({@code stored enchantments}) or for equipment. */
    public DescriptionMode descriptionsFor(boolean book) {
        return book ? bookDescriptions : gearDescriptions;
    }
}
