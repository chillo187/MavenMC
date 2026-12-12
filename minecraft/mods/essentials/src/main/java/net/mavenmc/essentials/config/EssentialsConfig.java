package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;

/**
 * Client settings of True Essentials, stored in {@code config/true_essentials.json}. One record per group of features
 * (a codec has at most 16 fields); in the file all options stand side by side.
 */
public record EssentialsConfig(InventorySettings inventory, MouseSettings mouse, RefillSettings refill, MarkerSettings marker,
                               BoxSettings box, StackSettings stacks,
                               BuildSettings build, GameplaySettings gameplay, BeamSettings beams, BeamItems beamItems) {
    public static final String MOD_ID = "true_essentials";

    public static final EssentialsConfig DEFAULTS =
            new EssentialsConfig(InventorySettings.DEFAULTS, MouseSettings.DEFAULTS, RefillSettings.DEFAULTS, MarkerSettings.DEFAULTS,
            BoxSettings.DEFAULTS, StackSettings.DEFAULTS, BuildSettings.DEFAULTS,
            GameplaySettings.DEFAULTS, BeamSettings.DEFAULTS, BeamItems.DEFAULTS);

    public static final Codec<EssentialsConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            InventorySettings.CODEC.forGetter(EssentialsConfig::inventory),
            MouseSettings.CODEC.forGetter(EssentialsConfig::mouse),
            RefillSettings.CODEC.forGetter(EssentialsConfig::refill),
            MarkerSettings.CODEC.forGetter(EssentialsConfig::marker),
            BoxSettings.CODEC.forGetter(EssentialsConfig::box),
            StackSettings.CODEC.forGetter(EssentialsConfig::stacks),
            BuildSettings.CODEC.forGetter(EssentialsConfig::build),
            GameplaySettings.CODEC.forGetter(EssentialsConfig::gameplay),
            BeamSettings.CODEC.forGetter(EssentialsConfig::beams),
            BeamItems.CODEC.forGetter(EssentialsConfig::beamItems)
    ).apply(instance, EssentialsConfig::new));

    public static final ConfigSpec<EssentialsConfig> SPEC = ConfigSpec.of(MOD_ID, CODEC, DEFAULTS);

    /** Opens the loot beam screen; set by the client (the button does nothing on a dedicated server). */
    private static volatile Runnable beamScreenOpener = () -> {
    };

    public static void setBeamScreenOpener(Runnable opener) {
        beamScreenOpener = opener;
    }

    public static final SettingsSchema<EssentialsConfig> SETTINGS = SettingsSchema.builder(EssentialsConfig.class)
            .category("inventory")
            .toggle("sorting", c -> c.inventory().sorting(), (c, value) -> c.with(c.inventory().withSorting(value)))
            .choice("sortOrder", SortOrder.class, c -> c.inventory().sortOrder(), (c, value) -> c.with(c.inventory().withSortOrder(value)))
            .toggle("includeHotbar", c -> c.inventory().includeHotbar(), (c, value) -> c.with(c.inventory().withIncludeHotbar(value)))
            .toggle("sortButton", c -> c.inventory().sortButton(), (c, value) -> c.with(c.inventory().withSortButton(value)))
            .toggle("matchingButton", c -> c.inventory().matchingButton(), (c, value) -> c.with(c.inventory().withMatchingButton(value)))
            .toggle("transferButton", c -> c.inventory().transferButton(), (c, value) -> c.with(c.inventory().withTransferButton(value)))
            .intRange("clicksPerTick", InventorySettings.MIN_CLICKS, InventorySettings.MAX_CLICKS, c -> c.inventory().clicksPerTick(), (c, value) -> c.with(c.inventory().withClicksPerTick(value)))
            .category("mouse")
            .toggle("shiftDrag", c -> c.mouse().shiftDrag(), (c, value) -> c.with(c.mouse().withShiftDrag(value)))
            .toggle("wheelMove", c -> c.mouse().wheelMove(), (c, value) -> c.with(c.mouse().withWheelMove(value)))
            .choice("wheelDirection", WheelDirection.class, c -> c.mouse().wheelDirection(), (c, value) -> c.with(c.mouse().withWheelDirection(value)))
            .category("refill")
            .toggle("autoRefill", c -> c.refill().autoRefill(), (c, value) -> c.with(c.refill().withAutoRefill(value)))
            .toggle("refillItems", c -> c.refill().refillItems(), (c, value) -> c.with(c.refill().withRefillItems(value)))
            .toggle("refillTools", c -> c.refill().refillTools(), (c, value) -> c.with(c.refill().withRefillTools(value)))
            .toggle("refillDropped", c -> c.refill().refillDropped(), (c, value) -> c.with(c.refill().withRefillDropped(value)))
            .toggle("refillBuckets", c -> c.refill().refillBuckets(), (c, value) -> c.with(c.refill().withRefillBuckets(value)))
            .toggle("refillFromHotbar", c -> c.refill().refillFromHotbar(), (c, value) -> c.with(c.refill().withRefillFromHotbar(value)))
            .toggle("refillFromBackpack", c -> c.refill().refillFromBackpack(), (c, value) -> c.with(c.refill().withRefillFromBackpack(value)))
            .category("marker")
            .toggle("highlightNew", c -> c.marker().highlightNew(), (c, value) -> c.with(c.marker().withHighlightNew(value)))
            .choice("markerColor", MarkerColor.class, c -> c.marker().markerColor(), (c, value) -> c.with(c.marker().withMarkerColor(value)))
            .choice("markerCorner", MarkerCorner.class, c -> c.marker().markerCorner(), (c, value) -> c.with(c.marker().withMarkerCorner(value)))
            .toggle("markerOnHotbar", c -> c.marker().markerOnHotbar(), (c, value) -> c.with(c.marker().withMarkerOnHotbar(value)))
            .toggle("clearOnHover", c -> c.marker().clearOnHover(), (c, value) -> c.with(c.marker().withClearOnHover(value)))
            .toggle("clearOnSelect", c -> c.marker().clearOnSelect(), (c, value) -> c.with(c.marker().withClearOnSelect(value)))
            .toggle("clearOnClose", c -> c.marker().clearOnClose(), (c, value) -> c.with(c.marker().withClearOnClose(value)))
            .category("shulker")
            .toggle("boxClicks", c -> c.box().boxClicks(), (c, value) -> c.with(c.box().withBoxClicks(value)))
            .toggle("boxPreview", c -> c.box().boxPreview(), (c, value) -> c.with(c.box().withBoxPreview(value)))
            .toggle("boxWheel", c -> c.box().boxWheel(), (c, value) -> c.with(c.box().withBoxWheel(value)))
            .toggle("boxDrag", c -> c.box().boxDrag(), (c, value) -> c.with(c.box().withBoxDrag(value)))
            .toggle("singleWithControl", c -> c.box().singleWithControl(), (c, value) -> c.with(c.box().withSingleWithControl(value)))
            .toggle("boxFillBar", c -> c.box().boxFillBar(), (c, value) -> c.with(c.box().withBoxFillBar(value)))
            .toggle("boxInsertHint", c -> c.box().boxInsertHint(), (c, value) -> c.with(c.box().withBoxInsertHint(value)))
            .toggle("enderChest", c -> c.box().enderChest(), (c, value) -> c.with(c.box().withEnderChest(value)))
            .category("stacking")
            .intRange("potionStackSize", 1, StackSettings.MAX_STACK, c -> c.stacks().potionStackSize(), (c, value) -> c.with(c.stacks().withPotionStackSize(value)))
            .intRange("stewStackSize", 1, StackSettings.MAX_STACK, c -> c.stacks().stewStackSize(), (c, value) -> c.with(c.stacks().withStewStackSize(value)))
            .intRange("throwCooldown", 0, StackSettings.MAX_COOLDOWN, c -> c.stacks().throwCooldown(), (c, value) -> c.with(c.stacks().withThrowCooldown(value)))
            .category("building")
            .toggle("invisibleFrames", c -> c.build().invisibleFrames(), (c, value) -> c.with(c.build().withInvisibleFrames(value)))
            .toggle("freeLadders", c -> c.build().freeLadders(), (c, value) -> c.with(c.build().withFreeLadders(value)))
            .toggle("climbableChains", c -> c.build().climbableChains(), (c, value) -> c.with(c.build().withClimbableChains(value)))
            .toggle("extendDownward", c -> c.build().extendDownward(), (c, value) -> c.with(c.build().withExtendDownward(value)))
            .toggle("connectFences", c -> c.build().connectFences(), (c, value) -> c.with(c.build().withConnectFences(value)))
            .toggle("armorStandArms", c -> c.build().armorStandArms(), (c, value) -> c.with(c.build().withArmorStandArms(value)))
            .toggle("armorStandPoses", c -> c.build().armorStandPoses(), (c, value) -> c.with(c.build().withArmorStandPoses(value)))
            .toggle("armorStandMenu", c -> c.build().armorStandMenu(), (c, value) -> c.with(c.build().withArmorStandMenu(value)))
            .toggle("shelfGlint", c -> c.build().shelfGlint(), (c, value) -> c.with(c.build().withShelfGlint(value)))
            .toggle("shelfNames", c -> c.build().shelfNames(), (c, value) -> c.with(c.build().withShelfNames(value)))
            .category("gameplay")
            .toggle("foodTooltip", c -> c.gameplay().foodTooltip(), (c, value) -> c.with(c.gameplay().withFoodTooltip(value)))
            .toggle("foodTooltipAlways", c -> c.gameplay().foodTooltipAlways(), (c, value) -> c.with(c.gameplay().withFoodTooltipAlways(value)))
            .toggle("saturationOverlay", c -> c.gameplay().saturationOverlay(), (c, value) -> c.with(c.gameplay().withSaturationOverlay(value)))
            .toggle("foodPreview", c -> c.gameplay().foodPreview(), (c, value) -> c.with(c.gameplay().withFoodPreview(value)))
            .toggle("foodPreviewOffhand", c -> c.gameplay().foodPreviewOffhand(), (c, value) -> c.with(c.gameplay().withFoodPreviewOffhand(value)))
            .toggle("exhaustionOverlay", c -> c.gameplay().exhaustionOverlay(), (c, value) -> c.with(c.gameplay().withExhaustionOverlay(value)))
            .toggle("healthPreview", c -> c.gameplay().healthPreview(), (c, value) -> c.with(c.gameplay().withHealthPreview(value)))
            .toggle("hudAnimations", c -> c.gameplay().hudAnimations(), (c, value) -> c.with(c.gameplay().withHudAnimations(value)))
            .intRange("flashAlpha", 0, 100, c -> c.gameplay().flashAlpha(), (c, value) -> c.with(c.gameplay().withFlashAlpha(value)))
            .toggle("foodDebug", c -> c.gameplay().foodDebug(), (c, value) -> c.with(c.gameplay().withFoodDebug(value)))
            .choice("armorDisplay", BarDisplay.class, c -> c.gameplay().armorDisplay(), (c, value) -> c.with(c.gameplay().withArmorDisplay(value)))
            .choice("heartDisplay", BarDisplay.class, c -> c.gameplay().heartDisplay(), (c, value) -> c.with(c.gameplay().withHeartDisplay(value)))
            .toggle("armorLimit40", c -> c.gameplay().armorLimit40(), (c, value) -> c.with(c.gameplay().withArmorLimit40(value)))
            .category("beams")
            .toggle("beamsEnabled", c -> c.beams().enabled(), (c, value) -> c.with(c.beams().withEnabled(value)))
            .action("beamScreen", () -> beamScreenOpener.run())
            .build();

    private EssentialsConfig with(InventorySettings value) {
        return new EssentialsConfig(value, mouse, refill, marker, box, stacks, build, gameplay, beams, beamItems);
    }

    private EssentialsConfig with(MouseSettings value) {
        return new EssentialsConfig(inventory, value, refill, marker, box, stacks, build, gameplay, beams, beamItems);
    }

    private EssentialsConfig with(RefillSettings value) {
        return new EssentialsConfig(inventory, mouse, value, marker, box, stacks, build, gameplay, beams, beamItems);
    }

    private EssentialsConfig with(MarkerSettings value) {
        return new EssentialsConfig(inventory, mouse, refill, value, box, stacks, build, gameplay, beams, beamItems);
    }

    private EssentialsConfig with(BoxSettings value) {
        return new EssentialsConfig(inventory, mouse, refill, marker, value, stacks, build, gameplay, beams, beamItems);
    }

    public EssentialsConfig with(BeamSettings value) {
        return new EssentialsConfig(inventory, mouse, refill, marker, box, stacks, build, gameplay, value, beamItems);
    }

    public EssentialsConfig with(BeamItems value) {
        return new EssentialsConfig(inventory, mouse, refill, marker, box, stacks, build, gameplay, beams, value);
    }

    public EssentialsConfig with(GameplaySettings value) {
        return new EssentialsConfig(inventory, mouse, refill, marker, box, stacks, build, value, beams, beamItems);
    }

    private EssentialsConfig with(BuildSettings value) {
        return new EssentialsConfig(inventory, mouse, refill, marker, box, stacks, value, gameplay, beams, beamItems);
    }

    private EssentialsConfig with(StackSettings value) {
        return new EssentialsConfig(inventory, mouse, refill, marker, box, value, build, gameplay, beams, beamItems);
    }
}
