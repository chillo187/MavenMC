package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;

/**
 * Client settings of True Essentials, stored in {@code config/true_essentials.json}. One record per group of features
 * (a codec has at most 16 fields); in the file all options stand side by side.
 */
public record EssentialsConfig(InventorySettings inventory, MouseSettings mouse, RefillSettings refill) {
    public static final String MOD_ID = "true_essentials";

    public static final EssentialsConfig DEFAULTS =
            new EssentialsConfig(InventorySettings.DEFAULTS, MouseSettings.DEFAULTS, RefillSettings.DEFAULTS);

    public static final Codec<EssentialsConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            InventorySettings.CODEC.forGetter(EssentialsConfig::inventory),
            MouseSettings.CODEC.forGetter(EssentialsConfig::mouse),
            RefillSettings.CODEC.forGetter(EssentialsConfig::refill)
    ).apply(instance, EssentialsConfig::new));

    public static final ConfigSpec<EssentialsConfig> SPEC = ConfigSpec.of(MOD_ID, CODEC, DEFAULTS);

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
            .build();

    private EssentialsConfig with(InventorySettings value) {
        return new EssentialsConfig(value, mouse, refill);
    }

    private EssentialsConfig with(MouseSettings value) {
        return new EssentialsConfig(inventory, value, refill);
    }

    private EssentialsConfig with(RefillSettings value) {
        return new EssentialsConfig(inventory, mouse, value);
    }
}
