package net.mavenmc.portals.design;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Which items can light a blueprint (owner decision 2026-12-12): three categories – tools (flint and steel), liquids
 * (every fluid bucket, also other mods' fluids: any {@link BucketItem} except the empty bucket) and items (a short list
 * of special items like the ender eye). The same check runs in the designer's list and on the server.
 */
public final class IgnitionItems {
    /** Categories of the ignition list. */
    public enum Category { TOOLS, LIQUIDS, ITEMS }

    /** Special items (EIGENER VORSCHLAG beyond the owner's ender eye). */
    private static final List<Item> SPECIAL = List.of(Items.ENDER_EYE, Items.ENDER_PEARL, Items.BLAZE_POWDER, Items.BLAZE_ROD,
            Items.GHAST_TEAR, Items.AMETHYST_SHARD, Items.ECHO_SHARD, Items.NETHER_STAR, Items.HEART_OF_THE_SEA, Items.DIAMOND,
            Items.EMERALD);

    private IgnitionItems() {
    }

    public static List<Item> items(Category category) {
        return switch (category) {
            case TOOLS -> List.of(Items.FLINT_AND_STEEL);
            case LIQUIDS -> {
                List<Item> buckets = new ArrayList<>();
                for (Item item : BuiltInRegistries.ITEM) {
                    if (item instanceof BucketItem && item != Items.BUCKET) {
                        buckets.add(item);
                    }
                }
                yield buckets;
            }
            case ITEMS -> SPECIAL;
        };
    }

    /** The ignition method for a chosen item, or {@code null} if the item may not light a portal. */
    public static Ignition method(Item item) {
        if (item == Items.FLINT_AND_STEEL) {
            return Ignition.FIRE;
        }
        if (item instanceof BucketItem && item != Items.BUCKET) {
            return Ignition.LIQUID;
        }
        return SPECIAL.contains(item) ? Ignition.ITEM : null;
    }

    public static Item item(String id) {
        Identifier parsed = Identifier.tryParse(id);
        return parsed == null ? Items.AIR : BuiltInRegistries.ITEM.getValue(parsed);
    }
}
