package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;

/**
 * Client settings of True Essentials, stored in {@code config/true_essentials.json}.
 *
 * @param sorting        sorting and transferring is on (key and buttons)
 * @param sortOrder      order of the items
 * @param includeHotbar  the hotbar is sorted and transferred with the inventory
 * @param sortButton     show the sort button
 * @param matchingButton show the button that moves matching items
 * @param transferButton show the button that moves everything
 * @param clicksPerTick  clicks per tick on servers without True Essentials
 * @param shiftDrag      Shift and dragging with the left button moves every stack passed over
 * @param wheelMove      the mouse wheel moves single items
 * @param wheelDirection meaning of the wheel direction
 */
public record EssentialsConfig(boolean sorting, SortOrder sortOrder, boolean includeHotbar, boolean sortButton,
                               boolean matchingButton, boolean transferButton, int clicksPerTick,
                               boolean shiftDrag, boolean wheelMove, WheelDirection wheelDirection) {
    public static final String MOD_ID = "true_essentials";
    public static final int MIN_CLICKS = 1;
    public static final int MAX_CLICKS = 20;

    public static final EssentialsConfig DEFAULTS = new EssentialsConfig(true, SortOrder.CREATIVE, false, true, true, true, 3,
            true, true, WheelDirection.NORMAL);

    public static final Codec<EssentialsConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "sorting", DEFAULTS.sorting()).forGetter(EssentialsConfig::sorting),
            ConfigField.of(ConfigField.enumCodec(SortOrder.class), "sortOrder", DEFAULTS.sortOrder()).forGetter(EssentialsConfig::sortOrder),
            ConfigField.of(Codec.BOOL, "includeHotbar", DEFAULTS.includeHotbar()).forGetter(EssentialsConfig::includeHotbar),
            ConfigField.of(Codec.BOOL, "sortButton", DEFAULTS.sortButton()).forGetter(EssentialsConfig::sortButton),
            ConfigField.of(Codec.BOOL, "matchingButton", DEFAULTS.matchingButton()).forGetter(EssentialsConfig::matchingButton),
            ConfigField.of(Codec.BOOL, "transferButton", DEFAULTS.transferButton()).forGetter(EssentialsConfig::transferButton),
            ConfigField.of(Codec.intRange(MIN_CLICKS, MAX_CLICKS), "clicksPerTick", DEFAULTS.clicksPerTick()).forGetter(EssentialsConfig::clicksPerTick),
            ConfigField.of(Codec.BOOL, "shiftDrag", DEFAULTS.shiftDrag()).forGetter(EssentialsConfig::shiftDrag),
            ConfigField.of(Codec.BOOL, "wheelMove", DEFAULTS.wheelMove()).forGetter(EssentialsConfig::wheelMove),
            ConfigField.of(ConfigField.enumCodec(WheelDirection.class), "wheelDirection", DEFAULTS.wheelDirection()).forGetter(EssentialsConfig::wheelDirection)
    ).apply(instance, EssentialsConfig::new));

    public static final ConfigSpec<EssentialsConfig> SPEC = ConfigSpec.of(MOD_ID, CODEC, DEFAULTS);

    public static final SettingsSchema<EssentialsConfig> SETTINGS = SettingsSchema.builder(EssentialsConfig.class)
            .category("inventory")
            .toggle("sorting", EssentialsConfig::sorting, EssentialsConfig::withSorting)
            .choice("sortOrder", SortOrder.class, EssentialsConfig::sortOrder, EssentialsConfig::withSortOrder)
            .toggle("includeHotbar", EssentialsConfig::includeHotbar, EssentialsConfig::withIncludeHotbar)
            .toggle("sortButton", EssentialsConfig::sortButton, EssentialsConfig::withSortButton)
            .toggle("matchingButton", EssentialsConfig::matchingButton, EssentialsConfig::withMatchingButton)
            .toggle("transferButton", EssentialsConfig::transferButton, EssentialsConfig::withTransferButton)
            .intRange("clicksPerTick", MIN_CLICKS, MAX_CLICKS, EssentialsConfig::clicksPerTick, EssentialsConfig::withClicksPerTick)
            .category("mouse")
            .toggle("shiftDrag", EssentialsConfig::shiftDrag, EssentialsConfig::withShiftDrag)
            .toggle("wheelMove", EssentialsConfig::wheelMove, EssentialsConfig::withWheelMove)
            .choice("wheelDirection", WheelDirection.class, EssentialsConfig::wheelDirection, EssentialsConfig::withWheelDirection)
            .build();

    public EssentialsConfig withSorting(boolean value) {
        return new EssentialsConfig(value, sortOrder, includeHotbar, sortButton, matchingButton, transferButton, clicksPerTick,
                shiftDrag, wheelMove, wheelDirection);
    }

    public EssentialsConfig withSortOrder(SortOrder value) {
        return new EssentialsConfig(sorting, value, includeHotbar, sortButton, matchingButton, transferButton, clicksPerTick,
                shiftDrag, wheelMove, wheelDirection);
    }

    public EssentialsConfig withIncludeHotbar(boolean value) {
        return new EssentialsConfig(sorting, sortOrder, value, sortButton, matchingButton, transferButton, clicksPerTick,
                shiftDrag, wheelMove, wheelDirection);
    }

    public EssentialsConfig withSortButton(boolean value) {
        return new EssentialsConfig(sorting, sortOrder, includeHotbar, value, matchingButton, transferButton, clicksPerTick,
                shiftDrag, wheelMove, wheelDirection);
    }

    public EssentialsConfig withMatchingButton(boolean value) {
        return new EssentialsConfig(sorting, sortOrder, includeHotbar, sortButton, value, transferButton, clicksPerTick,
                shiftDrag, wheelMove, wheelDirection);
    }

    public EssentialsConfig withTransferButton(boolean value) {
        return new EssentialsConfig(sorting, sortOrder, includeHotbar, sortButton, matchingButton, value, clicksPerTick,
                shiftDrag, wheelMove, wheelDirection);
    }

    public EssentialsConfig withClicksPerTick(int value) {
        return new EssentialsConfig(sorting, sortOrder, includeHotbar, sortButton, matchingButton, transferButton, value,
                shiftDrag, wheelMove, wheelDirection);
    }

    public EssentialsConfig withShiftDrag(boolean value) {
        return new EssentialsConfig(sorting, sortOrder, includeHotbar, sortButton, matchingButton, transferButton, clicksPerTick,
                value, wheelMove, wheelDirection);
    }

    public EssentialsConfig withWheelMove(boolean value) {
        return new EssentialsConfig(sorting, sortOrder, includeHotbar, sortButton, matchingButton, transferButton, clicksPerTick,
                shiftDrag, value, wheelDirection);
    }

    public EssentialsConfig withWheelDirection(WheelDirection value) {
        return new EssentialsConfig(sorting, sortOrder, includeHotbar, sortButton, matchingButton, transferButton, clicksPerTick,
                shiftDrag, wheelMove, value);
    }
}
