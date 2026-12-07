package net.mavenmc.backpacks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.TooltipDisplay;

/** Registers the five backpacks ({@code <tier>_backpack}). */
public final class BackpackItems {
    private static final Map<BackpackTier, BackpackItem> BACKPACKS = new EnumMap<>(BackpackTier.class);

    private BackpackItems() {
    }

    static void register() {
        for (BackpackTier tier : BackpackTier.values()) {
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TrueBackpacks.id(tier.itemId()));
            Item.Properties properties = new Item.Properties()
                    .stacksTo(1)
                    .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                    // The contents are shown as a slot grid (BackpackTooltip), not as vanilla's text lines.
                    .component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.CONTAINER, true))
                    .setId(key);
            if (tier.fireResistant()) {
                properties = properties.fireResistant();
            }
            BACKPACKS.put(tier, Registry.register(BuiltInRegistries.ITEM, key, new BackpackItem(tier, properties)));
        }
    }

    public static BackpackItem get(BackpackTier tier) {
        return BACKPACKS.get(tier);
    }

    /** Backpacks in tier order (creative tab order). */
    public static List<Item> creativeTabItems() {
        return Collections.unmodifiableList(new ArrayList<>(BACKPACKS.values()));
    }
}
