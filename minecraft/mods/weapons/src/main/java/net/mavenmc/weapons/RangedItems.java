package net.mavenmc.weapons;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

/**
 * Bows, longbows and crossbows in four handle tiers (spec section 3). The stick bow and crossbow are the vanilla
 * items; new are 3 bows, 3 crossbows and 4 longbows.
 */
public final class RangedItems {
    private static final List<Item> ITEMS = new ArrayList<>();

    private RangedItems() {
    }

    static void register() {
        for (RangedTier tier : RangedTier.values()) {
            if (tier != RangedTier.STICK) {
                register(tier.prefix() + "bow", tier.bowDurability(), p -> new TieredBowItem(tier, 1.0F, p));
            }
        }
        for (RangedTier tier : RangedTier.values()) {
            register(tier.prefix() + "longbow", tier.bowDurability(), p -> new LongbowItem(tier, p));
        }
        for (RangedTier tier : RangedTier.values()) {
            if (tier != RangedTier.STICK) {
                register(tier.prefix() + "crossbow", tier.crossbowDurability(), p -> new TieredCrossbowItem(tier, p));
            }
        }
    }

    private static void register(String path, int durability, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TrueWeapons.id(path));
        Item item = factory.apply(new Item.Properties().durability(durability).enchantable(1).setId(key));
        ITEMS.add(Registry.register(BuiltInRegistries.ITEM, key, item));
    }

    /** All ranged weapons in creative tab order (bows, longbows, crossbows). */
    public static List<Item> all() {
        return Collections.unmodifiableList(ITEMS);
    }
}
