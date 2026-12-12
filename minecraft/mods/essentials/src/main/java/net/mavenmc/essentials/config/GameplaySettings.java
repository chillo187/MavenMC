package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Gameplay: food values (package G1, port of AppleSkin) and the armor and heart bars (package G2).
 *
 * @param foodTooltip food values in the tooltip while holding Shift (AppleSkin)
 * @param foodTooltipAlways food values in the tooltip without Shift
 * @param saturationOverlay saturation on the hunger bar
 * @param foodPreview hunger and saturation the held food restores, flashing on the bar
 * @param foodPreviewOffhand also for food in the off-hand
 * @param exhaustionOverlay exhaustion as a bar behind the hunger bar
 * @param healthPreview health the held food will restore, flashing on the health bar
 * @param hudAnimations overlays shake with Minecraft's icon animations
 * @param flashAlpha opacity of the flashing icons at their most visible point, in percent
 * @param foodDebug hunger, saturation and exhaustion in the debug screen (F3)
 * @param armorDisplay how armor above 20 is shown
 * @param heartDisplay how health above 20 is shown
 * @param armorLimit40 armor value up to 40 instead of 30 (server rule)
 */
public record GameplaySettings(boolean foodTooltip,
        boolean foodTooltipAlways,
        boolean saturationOverlay,
        boolean foodPreview,
        boolean foodPreviewOffhand,
        boolean exhaustionOverlay,
        boolean healthPreview,
        boolean hudAnimations,
        int flashAlpha,
        boolean foodDebug,
        BarDisplay armorDisplay,
        BarDisplay heartDisplay,
        boolean armorLimit40) {
    public static final GameplaySettings DEFAULTS = new GameplaySettings(true, true, true, true, true, true, true, true, 65, true, BarDisplay.GOLDEN, BarDisplay.CLASSIC, true);

    static final MapCodec<GameplaySettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "foodTooltip", DEFAULTS.foodTooltip).forGetter(GameplaySettings::foodTooltip),
            ConfigField.of(Codec.BOOL, "foodTooltipAlways", DEFAULTS.foodTooltipAlways).forGetter(GameplaySettings::foodTooltipAlways),
            ConfigField.of(Codec.BOOL, "saturationOverlay", DEFAULTS.saturationOverlay).forGetter(GameplaySettings::saturationOverlay),
            ConfigField.of(Codec.BOOL, "foodPreview", DEFAULTS.foodPreview).forGetter(GameplaySettings::foodPreview),
            ConfigField.of(Codec.BOOL, "foodPreviewOffhand", DEFAULTS.foodPreviewOffhand).forGetter(GameplaySettings::foodPreviewOffhand),
            ConfigField.of(Codec.BOOL, "exhaustionOverlay", DEFAULTS.exhaustionOverlay).forGetter(GameplaySettings::exhaustionOverlay),
            ConfigField.of(Codec.BOOL, "healthPreview", DEFAULTS.healthPreview).forGetter(GameplaySettings::healthPreview),
            ConfigField.of(Codec.BOOL, "hudAnimations", DEFAULTS.hudAnimations).forGetter(GameplaySettings::hudAnimations),
            ConfigField.of(Codec.intRange(0, 100), "flashAlpha", DEFAULTS.flashAlpha).forGetter(GameplaySettings::flashAlpha),
            ConfigField.of(Codec.BOOL, "foodDebug", DEFAULTS.foodDebug).forGetter(GameplaySettings::foodDebug),
            ConfigField.of(ConfigField.enumCodec(BarDisplay.class), "armorDisplay", DEFAULTS.armorDisplay).forGetter(GameplaySettings::armorDisplay),
            ConfigField.of(ConfigField.enumCodec(BarDisplay.class), "heartDisplay", DEFAULTS.heartDisplay).forGetter(GameplaySettings::heartDisplay),
            ConfigField.of(Codec.BOOL, "armorLimit40", DEFAULTS.armorLimit40).forGetter(GameplaySettings::armorLimit40)
    ).apply(instance, GameplaySettings::new));

    public GameplaySettings withFoodTooltip(boolean value) {
        return new GameplaySettings(value, foodTooltipAlways, saturationOverlay, foodPreview, foodPreviewOffhand, exhaustionOverlay, healthPreview, hudAnimations, flashAlpha, foodDebug, armorDisplay, heartDisplay, armorLimit40);
    }

    public GameplaySettings withFoodTooltipAlways(boolean value) {
        return new GameplaySettings(foodTooltip, value, saturationOverlay, foodPreview, foodPreviewOffhand, exhaustionOverlay, healthPreview, hudAnimations, flashAlpha, foodDebug, armorDisplay, heartDisplay, armorLimit40);
    }

    public GameplaySettings withSaturationOverlay(boolean value) {
        return new GameplaySettings(foodTooltip, foodTooltipAlways, value, foodPreview, foodPreviewOffhand, exhaustionOverlay, healthPreview, hudAnimations, flashAlpha, foodDebug, armorDisplay, heartDisplay, armorLimit40);
    }

    public GameplaySettings withFoodPreview(boolean value) {
        return new GameplaySettings(foodTooltip, foodTooltipAlways, saturationOverlay, value, foodPreviewOffhand, exhaustionOverlay, healthPreview, hudAnimations, flashAlpha, foodDebug, armorDisplay, heartDisplay, armorLimit40);
    }

    public GameplaySettings withFoodPreviewOffhand(boolean value) {
        return new GameplaySettings(foodTooltip, foodTooltipAlways, saturationOverlay, foodPreview, value, exhaustionOverlay, healthPreview, hudAnimations, flashAlpha, foodDebug, armorDisplay, heartDisplay, armorLimit40);
    }

    public GameplaySettings withExhaustionOverlay(boolean value) {
        return new GameplaySettings(foodTooltip, foodTooltipAlways, saturationOverlay, foodPreview, foodPreviewOffhand, value, healthPreview, hudAnimations, flashAlpha, foodDebug, armorDisplay, heartDisplay, armorLimit40);
    }

    public GameplaySettings withHealthPreview(boolean value) {
        return new GameplaySettings(foodTooltip, foodTooltipAlways, saturationOverlay, foodPreview, foodPreviewOffhand, exhaustionOverlay, value, hudAnimations, flashAlpha, foodDebug, armorDisplay, heartDisplay, armorLimit40);
    }

    public GameplaySettings withHudAnimations(boolean value) {
        return new GameplaySettings(foodTooltip, foodTooltipAlways, saturationOverlay, foodPreview, foodPreviewOffhand, exhaustionOverlay, healthPreview, value, flashAlpha, foodDebug, armorDisplay, heartDisplay, armorLimit40);
    }

    public GameplaySettings withFlashAlpha(int value) {
        return new GameplaySettings(foodTooltip, foodTooltipAlways, saturationOverlay, foodPreview, foodPreviewOffhand, exhaustionOverlay, healthPreview, hudAnimations, value, foodDebug, armorDisplay, heartDisplay, armorLimit40);
    }

    public GameplaySettings withFoodDebug(boolean value) {
        return new GameplaySettings(foodTooltip, foodTooltipAlways, saturationOverlay, foodPreview, foodPreviewOffhand, exhaustionOverlay, healthPreview, hudAnimations, flashAlpha, value, armorDisplay, heartDisplay, armorLimit40);
    }

    public GameplaySettings withArmorDisplay(BarDisplay value) {
        return new GameplaySettings(foodTooltip, foodTooltipAlways, saturationOverlay, foodPreview, foodPreviewOffhand, exhaustionOverlay, healthPreview, hudAnimations, flashAlpha, foodDebug, value, heartDisplay, armorLimit40);
    }

    public GameplaySettings withHeartDisplay(BarDisplay value) {
        return new GameplaySettings(foodTooltip, foodTooltipAlways, saturationOverlay, foodPreview, foodPreviewOffhand, exhaustionOverlay, healthPreview, hudAnimations, flashAlpha, foodDebug, armorDisplay, value, armorLimit40);
    }

    public GameplaySettings withArmorLimit40(boolean value) {
        return new GameplaySettings(foodTooltip, foodTooltipAlways, saturationOverlay, foodPreview, foodPreviewOffhand, exhaustionOverlay, healthPreview, hudAnimations, flashAlpha, foodDebug, armorDisplay, heartDisplay, value);
    }
}
