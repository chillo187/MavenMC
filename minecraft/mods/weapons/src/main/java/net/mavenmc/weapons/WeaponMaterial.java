package net.mavenmc.weapons;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

/**
 * The eight weapon materials (spec section 2.2). Vanilla materials use the vanilla tool material, so damage,
 * durability, enchantability and repair items match the vanilla sword of the material.
 */
public enum WeaponMaterial {
    WOODEN("wooden", ToolMaterial.WOOD, false),
    STONE("stone", ToolMaterial.STONE, false),
    COPPER("copper", ToolMaterial.COPPER, false),
    IRON("iron", ToolMaterial.IRON, false),
    GOLDEN("golden", ToolMaterial.GOLD, false),
    AMETHYST("amethyst", Amethyst.MATERIAL, false),
    DIAMOND("diamond", ToolMaterial.DIAMOND, false),
    NETHERITE("netherite", ToolMaterial.NETHERITE, true);

    private final String id;
    private final ToolMaterial material;
    private final boolean fireResistant;

    WeaponMaterial(String id, ToolMaterial material, boolean fireResistant) {
        this.id = id;
        this.material = material;
        this.fireResistant = fireResistant;
    }

    public String id() {
        return id;
    }

    public ToolMaterial material() {
        return material;
    }

    /** Netherite weapons survive fire and lava, like vanilla netherite items. */
    public boolean fireResistant() {
        return fireResistant;
    }

    /**
     * Amethyst (owner decision 2026-12-05): diamond damage, 25 % less durability than diamond (1561 → 1171), iron
     * enchantability, repaired with amethyst shards. Mining tier like iron (only relevant for cobwebs).
     */
    private static final class Amethyst {
        static final TagKey<Item> REPAIR_ITEMS = TagKey.create(Registries.ITEM, TrueWeapons.id("amethyst_tool_materials"));
        static final ToolMaterial MATERIAL = new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, 1171, 8.0F, 3.0F, 14,
                REPAIR_ITEMS);
    }
}
