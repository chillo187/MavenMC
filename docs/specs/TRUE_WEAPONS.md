# Specification: True Weapons (`true_weapons`)

- **Status:** Approved by the owner 2026-12-05 (decisions in section 8). Balancing is done at the end (W5); until
  then the proposed values are used.
- **License:** GPL-3.0-or-later (owner decision 2026-12-05, same as True Combat).
- **Phase:** mod track (fifth mod, own chat)
- **Models and textures (owner decision 2026-12-05):** taken from Epic Fight (written permission, checked by the
  owner to cover True Weapons) and Basic Weapons (GPL-3.0); see section 5 and `CREDITS.md` of the mod.
- **Connection to True Combat:** data only, per `docs/guides/TRUE_COMBAT_WEAPONS.md`. True Weapons has no code
  dependency on True Combat; without it the weapons behave like vanilla weapons with their own stats.

## 1. Goal
Real weapons for the True Combat movesets: melee weapons in eight materials and stronger bows, longbows and
crossbows in four tiers. "Vanilla++": real 3D models, but close to the vanilla look.

## 2. Melee weapons

### 2.1 Weapon types (8)
| Type | Item id suffix | True Combat moveset | Hands |
|------|----------------|---------------------|-------|
| Dagger | `_dagger` | `true_combat:dagger` (built-in, dual wield) | one |
| Katana | `_katana` | `true_combat:katana` (built-in) | two |
| Tachi | `_tachi` | `true_combat:tachi` (built-in) | two |
| Longsword | `_longsword` | `true_combat:longsword` (built-in) | two |
| Greatsword | `_greatsword` | `true_combat:greatsword` (built-in) | two |
| Battle axe | `_battle_axe` | new type `true_weapons:battle_axe` – Epic Fight Extra axe moveset (since 2026-12-07) | one |
| Hammer | `_hammer` | new type `true_weapons:hammer` – Epic Fight Extra one-handed hammer moveset (since 2026-12-07) | one |

- Owner decision 2026-12-05: battle axe and hammer are **one-handed for now** and all use the **Epic Fight
  axe combos**. They get separate type ids so they can get their own movesets later without renaming.
- Vanilla axes stay tools (owner decision); the battle axe is a separate weapon item.
- The vanilla spear is not part of True Weapons (vanilla already has spears in all materials; True Combat gives
  them the spear moveset).
- Technical consequence: the Epic Fight axe animations (`axe_auto1`, `axe_auto2`, `axe_dash`, `axe_airslash`) and
  their swing data must be added to True Combat's converted animation set (Epic Fight has no axe stance or axe
  guard: default stances, sword guard). True Combat belongs to its own chat, so this is a **request** (status file);
  a ready change is on branch `request/true-combat-axe-animations`. True Weapons' type files
  (`data/true_weapons/true_combat/weapon_type/`) already reference `true_combat:classic_axe_*`; until the request is
  merged these attacks have no animation.

### 2.2 Materials (8)
Strength order (owner decision 2026-12-05): wood < stone < copper < iron < amethyst ≈ diamond < netherite;
gold stays weak but highly enchantable, as in vanilla.

| Material | Damage vs. vanilla sword of the material | Durability | Repair item |
|----------|-------------------------------------------|------------|-------------|
| Wood | vanilla wood | vanilla wood | planks |
| Stone | vanilla stone | vanilla stone | stone tool materials |
| Copper | vanilla copper | vanilla copper | copper ingot |
| Iron | vanilla iron | vanilla iron | iron ingot |
| Gold | vanilla gold | vanilla gold | gold ingot |
| Amethyst | **same as diamond** | **75 % of diamond** | amethyst shard |
| Diamond | vanilla diamond | vanilla diamond | diamond |
| Netherite | vanilla netherite (smithing upgrade from diamond) | vanilla netherite | netherite ingot |

Enchantability follows the vanilla material; amethyst uses the iron value (tunable).

### 2.3 Stats per type (proposal, tuned in W1 on the animation bench)
Damage = vanilla sword damage of the material + type offset. Attack speed per type (equals the weapon type's
`attack_speed`, so animations play at Epic Fight speed).

| Type | Damage offset | Attack speed | Iron example |
|------|---------------|--------------|--------------|
| Dagger | −2 | 2.4 | 4 |
| Katana | 0 | 2.0 | 6 |
| Tachi | +1 | 1.2 | 7 |
| Longsword | +1 | 1.2 | 7 |
| Greatsword | +4 | 1.0 | 10 |
| Battle axe | +2 | 0.9 | 8 |
| Hammer | +3 | 0.8 | 9 |

Total: **56 melee weapons** (7 types × 8 materials). The club was removed on 2026-12-07 (owner decision).

## 3. Ranged weapons
Owner decision 2026-12-05: bow, longbow and crossbow each in four tiers by the handle material:
**stick < bamboo < blaze rod < breeze rod**. Higher tier = better.

- **Stick tier of bow and crossbow = the vanilla items** (unchanged, same recipe). New: bamboo, blaze rod and
  breeze rod bows and crossbows, and the longbow in all four tiers.
  → **10 new ranged items** (3 bows, 3 crossbows, 4 longbows).
- Tier effects (proposal): arrow damage × 1.0 / 1.15 / 1.3 / 1.5, durability 384 / 500 / 700 / 1000 (bow and
  longbow; crossbow from its vanilla 465 upward in the same steps).
- Longbow vs. bow of the same tier (owner decision 2026-12-06, values of the "Longbow" mod): 2.25× draw time
  (45 ticks), +50 % arrow speed (range), spread 0.25 of a bow, +25 % damage (×1.25 – the Longbow mod itself adds +1.5 base damage; owner kept ×1.25 on
  2026-12-13); zoom while drawing. Full power only after 45 ticks; below ~6 ticks no arrow (as in the Longbow mod).
- Looks (owner decision 2026-12-06): Extra Bows frames per tier (bamboo, blaze, breeze recoloured; blaze and breeze
  restrung), Extra Bows 3D composite models (3D arrow in the hand, loaded ammo incl. multishot on crossbows),
  longbow design of the Longbow mod recoloured per tier. All sources used with the owner's permission.
- Enchantments: the same as the vanilla item (bow enchantments for bows/longbows, crossbow enchantments for
  crossbows).

## 4. Recipes
Generated by `tools/weapons/generate_recipes.py` (W4, shapes proposed by development 2026-12-06, owner check in-game).
- Melee weapons: crafting table, one shape per type, the same for every material (M = material via the vanilla
  tool-material tag, amethyst = `true_weapons:amethyst_tool_materials`; S = stick). Netherite only via smithing table
  (diamond weapon + netherite upgrade template + netherite ingot).

  | Type | Shape (rows) | Type | Shape (rows) |
  |---|---|---|---|
  | Dagger | `M` / `S` | Greatsword | ` M ` / `MMM` / ` S ` |
  | Katana | `  M` / ` M ` / `S  ` | Battle axe | `MMM` / `MSM` / ` S ` |
  | Tachi | `  M` / ` MM` / `S  ` | Hammer | `MMM` / `MMM` / ` S ` |
  | Longsword | ` M ` / ` M ` / `MSM` | | |
- Ranged weapons: vanilla bow/crossbow shapes with the stick replaced by bamboo, blaze rod or breeze rod; longbow
  (all four tiers) `##X` / `# X` / `##X` (# = handle, X = string).
- All recipes appear in the recipe book (vanilla-style unlock advancements: unlocked when the player has the
  material, netherite when they have the diamond weapon).

## 4a. Training dummy (owner request 2026-12-06)
- Placeable entity for damage tests, only from the creative inventory (no recipe), no armour or equipment.
- Shows the damage of each hit (rising numbers) and the DPS of the current fight above it; red hurt flash and a short
  wobble like a mob; never dies. Hit markers stay projectile-only. Own look (wood and burlap), no third-party assets.

## 5. Look
- **Models and textures from existing mods** (owner decision 2026-12-05, replaces the own 3D models of the first W2):
  - dagger, katana (= uchigatana), tachi, longsword, greatsword: **Epic Fight**'s item models and textures, used and
    modified with the Epic Fight team's written permission (the owner checked that it covers True Weapons, models
    and textures included);
  - hammer: **Basic Weapons** by Khazoda (code and assets GPL-3.0); in the hands a thick 3D head built like
    **Awesome 3D Mace** by Lupin and luavixen (used with permission, owner 2026-12-07), which also gives the vanilla
    mace its 3D model in the hands;
  - battle axe: **Simple Battleaxes** by CodenameAwesome (used with the author's permission, obtained by the owner
    2026-12-05); wood, stone, iron, diamond 1:1, gold/copper/amethyst/netherite recoloured (netherite = vanilla
    netherite axe colours), 15 % larger than vanilla tools in the hand;
  - sizes in the hand (owner 2026-12-05): hammer as large as the vanilla mace;
  - materials a source lacks (copper and amethyst everywhere, all materials of the katana) are recoloured from the
    source's iron texture with the material's palette.
- Inventory, item frame and ground show the source's GUI texture where it has one (Epic Fight's `*_gui`), the hands
  the larger held texture with the source's own hand transforms (`minecraft:select` on `display_context`).
- Names: **material + type** (owner decision), e.g. "Eisen-Katana" / "Iron Katana", "Diamant-Großschwert";
  German and English texts.
- Own creative tab "True Weapons".
- Generator: `tools/weapons/generate_assets.py` (needs local checkouts of both sources, see its docstring).

## 6. Work packages
| Package | Content | Owner check |
|---------|---------|-------------|
| W1 | Mod skeleton, 64 melee items with stats and weapon types, three new types with the axe combos (True Combat update), placeholder models | fight with all types |
| W2 | Models and textures for the melee weapons (Epic Fight, Basic Weapons, own battle axe) | look in hand, inventory, sheathed |
| W3 | Bows, crossbows, longbows in four tiers (behaviour, models, textures) | shooting, draw time |
| W4 | All recipes, netherite smithing, recipe book | crafting |
| W5 | Balancing (owner), game tests, animation bench check, benchmark, 0.1.0 prepared (published together with all mods, owner decision 2026-12-05) | final check – done 2026-12-06 |

## 7. Out of scope for 0.1.0
New movesets for the hammer, two-handed variants, own animations, special abilities, new arrow types, shields.

## 8. Owner decisions (2026-12-05)
1. Weapon types: dagger, katana, tachi, longsword, greatsword, hammer, battle axe (club removed 2026-12-07, owner); spear stays vanilla.
2. Hammer, battle axe: one-handed for now, all with the Epic Fight axe combos.
3. Materials: wood, stone, copper, iron, gold, amethyst, diamond, netherite; copper < iron < amethyst (diamond
   damage, 25 % less durability) < diamond < netherite.
4. Bow, longbow, crossbow in four tiers: stick, bamboo, blaze rod, breeze rod.
5. Names: material + type.
6. Look: models and textures taken from Epic Fight (permission checked by the owner) and Basic Weapons (GPL-3.0); missing weapons from Basic Weapons; colour per material (revised 2026-12-05, first version said inspiration only).
7. Inventory icon flat, 3D model in the hand; license GPL-3.0-or-later; spec approved, balancing at the end.
