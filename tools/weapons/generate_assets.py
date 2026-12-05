#!/usr/bin/env python3
"""Writes True Weapons' data-driven resources: item model definitions, models, language files and tags.

The weapon list (types x materials) must match WeaponKind and WeaponMaterial in the Java code; the game test
checks that every registered item has its model and names. Run from the repository root:

    python3 tools/weapons/generate_assets.py

W1: placeholder models reuse vanilla textures and True Combat's test-weapon proportions; W2 replaces them with
our own 3D models (spec docs/specs/TRUE_WEAPONS.md).
"""
import json
import os

ROOT = "minecraft/mods/weapons/src/main/resources"
NS = "true_weapons"
COMBAT_TEST_MODELS = "minecraft/mods/combat/src/main/resources/assets/true_combat/models/item/test"

# id, English, German, placeholder texture prefix (vanilla item/<prefix>_<suffix>)
MATERIALS = [
    ("wooden", "Wooden", "Holz", "wooden"),
    ("stone", "Stone", "Stein", "stone"),
    ("copper", "Copper", "Kupfer", "copper"),
    ("iron", "Iron", "Eisen", "iron"),
    ("golden", "Golden", "Gold", "golden"),
    ("amethyst", "Amethyst", "Amethyst", "diamond"),
    ("diamond", "Diamond", "Diamant", "diamond"),
    ("netherite", "Netherite", "Netherit", "netherite"),
]
# id, English, German, placeholder (vanilla suffix or full texture), test model whose display is reused
TYPES = [
    ("dagger", "Dagger", "Dolch", "sword", "dagger"),
    ("katana", "Katana", "Katana", "sword", "katana"),
    ("tachi", "Tachi", "Tachi", "sword", "tachi"),
    ("longsword", "Longsword", "Langschwert", "sword", "longsword"),
    ("greatsword", "Greatsword", "Großschwert", "sword", "greatsword"),
    ("battle_axe", "Battle Axe", "Streitaxt", "axe", None),
    ("hammer", "Hammer", "Hammer", "minecraft:item/mace", None),
    ("club", "Club", "Keule", "shovel", None),
]
ENCHANTABLE_TAGS = ["sword", "sharp_weapon", "weapon", "fire_aspect", "durability", "vanishing"]


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def main():
    ids = []
    en = {"itemGroup.true_weapons": "True Weapons"}
    de = {"itemGroup.true_weapons": "True Weapons"}
    for type_id, type_en, type_de, placeholder, test_model in TYPES:
        template = {"parent": "minecraft:item/handheld"}
        if test_model:
            source = json.load(open(os.path.join(COMBAT_TEST_MODELS, test_model + ".json")))
            template["display"] = source["display"]
        write(f"assets/{NS}/models/item/template/{type_id}.json", template)
        for mat_id, mat_en, mat_de, mat_tex in MATERIALS:
            item = f"{mat_id}_{type_id}"
            ids.append(item)
            texture = placeholder if ":" in placeholder else f"minecraft:item/{mat_tex}_{placeholder}"
            write(f"assets/{NS}/models/item/{item}.json",
                  {"parent": f"{NS}:item/template/{type_id}", "textures": {"layer0": texture}})
            write(f"assets/{NS}/items/{item}.json", {"model": {"type": "minecraft:model", "model": f"{NS}:item/{item}"}})
            en[f"item.{NS}.{item}"] = f"{mat_en} {type_en}"
            de[f"item.{NS}.{item}"] = f"{mat_de}-{type_de}"
    write(f"assets/{NS}/lang/en_us.json", en)
    write(f"assets/{NS}/lang/de_de.json", de)
    for tag in ENCHANTABLE_TAGS:
        write(f"data/minecraft/tags/item/enchantable/{tag}.json", {"values": [f"{NS}:{i}" for i in ids]})
    write(f"data/{NS}/tags/item/amethyst_tool_materials.json", {"values": ["minecraft:amethyst_shard"]})
    print(f"wrote resources for {len(ids)} weapons")


if __name__ == "__main__":
    main()
