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

/** Registers the backpack in its five designs ({@code <design>_backpack}). */
public final class BackpackItems {
    private static final Map<BackpackDesign, BackpackItem> BACKPACKS = new EnumMap<>(BackpackDesign.class);

    private BackpackItems() {
    }

    static void register() {
        for (BackpackDesign design : BackpackDesign.values()) {
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TrueBackpacks.id(design.itemId()));
            Item.Properties properties = new Item.Properties()
                    .stacksTo(1)
                    .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                    // The contents are shown as a slot grid (BackpackTooltip), not as vanilla's text lines.
                    .component(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT.withHidden(DataComponents.CONTAINER, true))
                    .component(BackpackSlots.Components.UNLOCKED, BackpackSlots.START)
                    // Every backpack survives fire and lava (owner decision 2026-12-08).
                    .fireResistant()
                    .setId(key);
            BACKPACKS.put(design, Registry.register(BuiltInRegistries.ITEM, key, new BackpackItem(design, properties)));
        }
    }

    public static BackpackItem get(BackpackDesign design) {
        return BACKPACKS.get(design);
    }

    /** Backpacks in design order (creative tab order). */
    public static List<Item> creativeTabItems() {
        return Collections.unmodifiableList(new ArrayList<>(BACKPACKS.values()));
    }
}
