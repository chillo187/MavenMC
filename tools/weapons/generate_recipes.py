#!/usr/bin/env python3
"""Writes the True Weapons recipes and their recipe-book unlocks (spec docs/specs/TRUE_WEAPONS.md section 4, W4).

Melee: one crafting shape per weapon type, the same for every material (like vanilla tools); netherite only via the
smithing table (diamond weapon + netherite upgrade template + netherite ingot). Ranged: vanilla bow/crossbow shapes
with the stick replaced by the tier's handle material; the longbow has its own, taller shape.

Recipe-book unlocks work like vanilla: an advancement grants the recipe once the player has the material (or the
diamond weapon for netherite). Run: python3 tools/weapons/generate_recipes.py
"""
import json
import os
import shutil

ROOT = os.path.join(os.path.dirname(__file__), "../../minecraft/mods/weapons/src/main/resources/data/true_weapons")
NS = "true_weapons"

# Material id -> the vanilla tool-material tag (the same items repair the weapon).
MATERIALS = {
    "wooden": "#minecraft:wooden_tool_materials",
    "stone": "#minecraft:stone_tool_materials",
    "copper": "#minecraft:copper_tool_materials",
    "iron": "#minecraft:iron_tool_materials",
    "golden": "#minecraft:gold_tool_materials",
    "amethyst": f"#{NS}:amethyst_tool_materials",
    "diamond": "#minecraft:diamond_tool_materials",
}

# M = material, S = stick. No shape matches a vanilla recipe (sword, axe, spear, tools) or another weapon type.
MELEE_SHAPES = {
    "dagger": ["M",
               "S"],
    "katana": ["  M",
               " M ",
               "S  "],
    "tachi": ["  M",
              " MM",
              "S  "],
    "longsword": [" M ",
                  " M ",
                  "MSM"],
    "greatsword": [" M ",
                   "MMM",
                   " S "],
    "battle_axe": ["MMM",
                   "MSM",
                   " S "],
    "hammer": ["MMM",
               "MMM",
               " S "],
    "club": [" MM",
             " MM",
             "S  "],
}

# Ranged tier prefix -> handle item (the stick bow and crossbow are vanilla items with vanilla recipes).
HANDLES = {"": "minecraft:stick", "bamboo_": "minecraft:bamboo", "blaze_": "minecraft:blaze_rod",
           "breeze_": "minecraft:breeze_rod"}
BOW = [" #X",
       "# X",
       " #X"]
LONGBOW = ["##X",
           "# X",
           "##X"]
CROSSBOW = ["#$#",
            "~&~",
            " # "]


def write(path, data):
    path = os.path.join(ROOT, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as file:
        json.dump(data, file, indent=2, ensure_ascii=False)
        file.write("\n")


def shaped(name, pattern, key, unlock):
    write(f"recipe/{name}.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "key": key,
                                  "pattern": pattern, "result": {"id": f"{NS}:{name}"}})
    advancement(name, unlock)


def advancement(name, unlock):
    """Vanilla-style recipe unlock: the recipe appears in the recipe book once the player has the item."""
    write(f"advancement/recipes/combat/{name}.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {"recipe": f"{NS}:{name}"}},
            "has_material": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": unlock}]}},
        },
        "requirements": [["has_the_recipe", "has_material"]],
        "rewards": {"recipes": [f"{NS}:{name}"]},
    })


def main():
    for folder in ("recipe", "advancement/recipes"):
        shutil.rmtree(os.path.join(ROOT, folder), ignore_errors=True)
    count = 0
    for kind, pattern in MELEE_SHAPES.items():
        for material, tag in MATERIALS.items():
            shaped(f"{material}_{kind}", pattern, {"M": tag, "S": "minecraft:stick"}, tag)
            count += 1
        name = f"netherite_{kind}"
        write(f"recipe/{name}_smithing.json", {
            "type": "minecraft:smithing_transform",
            "template": "minecraft:netherite_upgrade_smithing_template",
            "base": f"{NS}:diamond_{kind}",
            "addition": "#minecraft:netherite_tool_materials",
            "result": {"id": f"{NS}:{name}"}})
        advancement(f"{name}_smithing", f"{NS}:diamond_{kind}")
        count += 1
    for prefix, handle in HANDLES.items():
        shaped(f"{prefix}longbow", LONGBOW, {"#": handle, "X": "minecraft:string"}, handle)
        count += 1
        if prefix:
            shaped(f"{prefix}bow", BOW, {"#": handle, "X": "minecraft:string"}, handle)
            shaped(f"{prefix}crossbow", CROSSBOW, {"#": handle, "$": "minecraft:iron_ingot", "~": "minecraft:string",
                                                   "&": "minecraft:tripwire_hook"}, handle)
            count += 2
    print(f"wrote {count} recipes")


if __name__ == "__main__":
    main()
