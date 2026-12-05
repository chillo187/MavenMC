package net.mavenmc.weapons;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

/** Registers the 64 melee weapons ({@link WeaponKind} × {@link WeaponMaterial}), ids {@code <material>_<type>}. */
public final class WeaponItems {
    private static final Map<Item, Weapon> WEAPONS = new LinkedHashMap<>();

    /** A registered weapon: its item, type and material. */
    public record Weapon(Item item, WeaponKind kind, WeaponMaterial material) {
    }

    private WeaponItems() {
    }

    static void register() {
        for (WeaponKind kind : WeaponKind.values()) {
            for (WeaponMaterial material : WeaponMaterial.values()) {
                ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, TrueWeapons.id(material.id() + "_" + kind.id()));
                Item.Properties properties = new Item.Properties()
                        .sword(material.material(), kind.swordDamage(), kind.swordSpeed())
                        .setId(key);
                if (material.fireResistant()) {
                    properties = properties.fireResistant();
                }
                Item item = Registry.register(BuiltInRegistries.ITEM, key, new Item(properties));
                WEAPONS.put(item, new Weapon(item, kind, material));
            }
        }
    }

    /** All weapons in creative tab order (by type, then material). */
    public static List<Weapon> all() {
        return Collections.unmodifiableList(new ArrayList<>(WEAPONS.values()));
    }

    /** The weapon entry of an item, or {@code null} for items of other mods. */
    public static Weapon get(Item item) {
        return WEAPONS.get(item);
    }
}
