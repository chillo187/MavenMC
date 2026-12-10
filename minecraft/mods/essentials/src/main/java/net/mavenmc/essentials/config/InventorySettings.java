package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Sorting and transferring items (package E1).
 *
 * @param sorting        sorting and transferring is on (key and buttons)
 * @param sortOrder      order of the items
 * @param includeHotbar  the hotbar is sorted and transferred with the inventory
 * @param sortButton     show the sort button
 * @param matchingButton show the button that moves matching items
 * @param transferButton show the button that moves everything
 * @param clicksPerTick  clicks per tick on servers without True Essentials
 */
public record InventorySettings(boolean sorting, SortOrder sortOrder, boolean includeHotbar,
                                boolean sortButton, boolean matchingButton, boolean transferButton,
                                int clicksPerTick) {
    public static final int MIN_CLICKS = 1;
    public static final int MAX_CLICKS = 20;

    public static final InventorySettings DEFAULTS = new InventorySettings(true, SortOrder.CREATIVE, false, true, true, true, 3);

    static final MapCodec<InventorySettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "sorting", DEFAULTS.sorting).forGetter(InventorySettings::sorting),
            ConfigField.of(ConfigField.enumCodec(SortOrder.class), "sortOrder", DEFAULTS.sortOrder).forGetter(InventorySettings::sortOrder),
            ConfigField.of(Codec.BOOL, "includeHotbar", DEFAULTS.includeHotbar).forGetter(InventorySettings::includeHotbar),
            ConfigField.of(Codec.BOOL, "sortButton", DEFAULTS.sortButton).forGetter(InventorySettings::sortButton),
            ConfigField.of(Codec.BOOL, "matchingButton", DEFAULTS.matchingButton).forGetter(InventorySettings::matchingButton),
            ConfigField.of(Codec.BOOL, "transferButton", DEFAULTS.transferButton).forGetter(InventorySettings::transferButton),
            ConfigField.of(Codec.intRange(MIN_CLICKS, MAX_CLICKS), "clicksPerTick", DEFAULTS.clicksPerTick).forGetter(InventorySettings::clicksPerTick)
    ).apply(instance, InventorySettings::new));

    public InventorySettings withSorting(boolean value) {
        return new InventorySettings(value, sortOrder, includeHotbar, sortButton, matchingButton, transferButton, clicksPerTick);
    }

    public InventorySettings withSortOrder(SortOrder value) {
        return new InventorySettings(sorting, value, includeHotbar, sortButton, matchingButton, transferButton, clicksPerTick);
    }

    public InventorySettings withIncludeHotbar(boolean value) {
        return new InventorySettings(sorting, sortOrder, value, sortButton, matchingButton, transferButton, clicksPerTick);
    }

    public InventorySettings withSortButton(boolean value) {
        return new InventorySettings(sorting, sortOrder, includeHotbar, value, matchingButton, transferButton, clicksPerTick);
    }

    public InventorySettings withMatchingButton(boolean value) {
        return new InventorySettings(sorting, sortOrder, includeHotbar, sortButton, value, transferButton, clicksPerTick);
    }

    public InventorySettings withTransferButton(boolean value) {
        return new InventorySettings(sorting, sortOrder, includeHotbar, sortButton, matchingButton, value, clicksPerTick);
    }

    public InventorySettings withClicksPerTick(int value) {
        return new InventorySettings(sorting, sortOrder, includeHotbar, sortButton, matchingButton, transferButton, value);
    }
}
