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

/** Registers the five backpacks ({@code <tier>_backpack}) and the temporary model preview items. */
public final class BackpackItems {
    private static final Map<BackpackTier, BackpackItem> BACKPACKS = new EnumMap<>(BackpackTier.class);
    private static final List<Item> PREVIEWS = new ArrayList<>();

    /**
     * Model previews for the owner's model choice (spec section 9, decision 11): decoration only, removed once the
     * owner has picked a model.
     */
    static final List<String> PREVIEW_IDS = List.of("preview_vintage", "preview_trekking");

    private BackpackItems() {
    }

    static void register() {
        for (BackpackTier tier : BackpackTier.values()) {
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TrueBackpacks.id(tier.itemId()));
            Item.Properties properties = new Item.Properties()
                    .stacksTo(1)
                    .component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
                    .setId(key);
            if (tier.fireResistant()) {
                properties = properties.fireResistant();
            }
            BACKPACKS.put(tier, Registry.register(BuiltInRegistries.ITEM, key, new BackpackItem(tier, properties)));
        }
        for (String id : PREVIEW_IDS) {
            ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TrueBackpacks.id(id));
            PREVIEWS.add(Registry.register(BuiltInRegistries.ITEM, key, new Item(new Item.Properties().stacksTo(1).setId(key))));
        }
    }

    public static BackpackItem get(BackpackTier tier) {
        return BACKPACKS.get(tier);
    }

    /** Backpacks in tier order, then the model previews (creative tab order). */
    public static List<Item> creativeTabItems() {
        List<Item> items = new ArrayList<>(BACKPACKS.values());
        items.addAll(PREVIEWS);
        return Collections.unmodifiableList(items);
    }
}
