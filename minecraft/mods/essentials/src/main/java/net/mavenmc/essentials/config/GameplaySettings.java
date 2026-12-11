package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Gameplay (packages G1 to G3): food values like AppleSkin, the golden armor bar, loot beams.
 *
 * @param foodValues         food and saturation in the tooltip of food
 * @param saturationOverlay  gold outline on the hunger bar for saturation
 * @param exhaustionOverlay  bar behind the hunger bar for exhaustion (needs the server mod)
 * @param foodPreview        held food: the hunger and saturation it gives flash on the bar
 * @param goldenArmor        armor above 20 shown as gold icons over the armor bar
 * @param armorLimit40       armor value up to 40 instead of 30 (server rule)
 * @param lootBeams          beams of light on dropped items
 * @param lootBeamRarity     least rarity for a beam; named items always
 * @param lootBeamHeight     beam height in blocks
 */
public record GameplaySettings(boolean foodValues, boolean saturationOverlay, boolean exhaustionOverlay, boolean foodPreview,
                               boolean goldenArmor, boolean armorLimit40, boolean lootBeams, LootRarity lootBeamRarity, int lootBeamHeight) {
    public static final int MAX_BEAM_HEIGHT = 8;
    public static final GameplaySettings DEFAULTS = new GameplaySettings(true, true, true, true, true, true, true, LootRarity.UNCOMMON, 2);

    static final MapCodec<GameplaySettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "foodValues", DEFAULTS.foodValues).forGetter(GameplaySettings::foodValues),
            ConfigField.of(Codec.BOOL, "saturationOverlay", DEFAULTS.saturationOverlay).forGetter(GameplaySettings::saturationOverlay),
            ConfigField.of(Codec.BOOL, "exhaustionOverlay", DEFAULTS.exhaustionOverlay).forGetter(GameplaySettings::exhaustionOverlay),
            ConfigField.of(Codec.BOOL, "foodPreview", DEFAULTS.foodPreview).forGetter(GameplaySettings::foodPreview),
            ConfigField.of(Codec.BOOL, "goldenArmor", DEFAULTS.goldenArmor).forGetter(GameplaySettings::goldenArmor),
            ConfigField.of(Codec.BOOL, "armorLimit40", DEFAULTS.armorLimit40).forGetter(GameplaySettings::armorLimit40),
            ConfigField.of(Codec.BOOL, "lootBeams", DEFAULTS.lootBeams).forGetter(GameplaySettings::lootBeams),
            ConfigField.of(ConfigField.enumCodec(LootRarity.class), "lootBeamRarity", DEFAULTS.lootBeamRarity).forGetter(GameplaySettings::lootBeamRarity),
            ConfigField.of(Codec.intRange(1, MAX_BEAM_HEIGHT), "lootBeamHeight", DEFAULTS.lootBeamHeight).forGetter(GameplaySettings::lootBeamHeight)
    ).apply(instance, GameplaySettings::new));

    public GameplaySettings withFoodValues(boolean value) {
        return new GameplaySettings(value, saturationOverlay, exhaustionOverlay, foodPreview, goldenArmor, armorLimit40, lootBeams, lootBeamRarity, lootBeamHeight);
    }

    public GameplaySettings withSaturationOverlay(boolean value) {
        return new GameplaySettings(foodValues, value, exhaustionOverlay, foodPreview, goldenArmor, armorLimit40, lootBeams, lootBeamRarity, lootBeamHeight);
    }

    public GameplaySettings withExhaustionOverlay(boolean value) {
        return new GameplaySettings(foodValues, saturationOverlay, value, foodPreview, goldenArmor, armorLimit40, lootBeams, lootBeamRarity, lootBeamHeight);
    }

    public GameplaySettings withFoodPreview(boolean value) {
        return new GameplaySettings(foodValues, saturationOverlay, exhaustionOverlay, value, goldenArmor, armorLimit40, lootBeams, lootBeamRarity, lootBeamHeight);
    }

    public GameplaySettings withGoldenArmor(boolean value) {
        return new GameplaySettings(foodValues, saturationOverlay, exhaustionOverlay, foodPreview, value, armorLimit40, lootBeams, lootBeamRarity, lootBeamHeight);
    }

    public GameplaySettings withArmorLimit40(boolean value) {
        return new GameplaySettings(foodValues, saturationOverlay, exhaustionOverlay, foodPreview, goldenArmor, value, lootBeams, lootBeamRarity, lootBeamHeight);
    }

    public GameplaySettings withLootBeams(boolean value) {
        return new GameplaySettings(foodValues, saturationOverlay, exhaustionOverlay, foodPreview, goldenArmor, armorLimit40, value, lootBeamRarity, lootBeamHeight);
    }

    public GameplaySettings withLootBeamRarity(LootRarity value) {
        return new GameplaySettings(foodValues, saturationOverlay, exhaustionOverlay, foodPreview, goldenArmor, armorLimit40, lootBeams, value, lootBeamHeight);
    }

    public GameplaySettings withLootBeamHeight(int value) {
        return new GameplaySettings(foodValues, saturationOverlay, exhaustionOverlay, foodPreview, goldenArmor, armorLimit40, lootBeams, lootBeamRarity, value);
    }
}
