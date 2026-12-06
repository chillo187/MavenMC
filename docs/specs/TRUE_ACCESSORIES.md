# True Accessories – specification (draft)

_Status: draft 2026-12-06, waiting for the owner's answers to the open questions (section 9)._
_Owned by the True Accessories chat (see `docs/status/README.md`)._

## 1. Goal
Jewellery and accessories in extra equipment slots – rings, a necklace and a head piece – that fit the vanilla
look and give small, readable bonuses. Mod id `true_accessories`, Java package `net.mavenmc.accessories`,
folder `minecraft/mods/accessories`.

## 2. References and licences (checked 2026-12-06)
| Mod | Licence | How we may use it |
|-----|---------|-------------------|
| Trinkets Updated (Patbox fork of Trinkets, Fabric + NeoForge, 26.3) | MIT | **our slot library** (already bundled by True Backpacks, ADR-0018); source, wiki and test mod may be read |
| Trinkets (original, emilyploszaj) | MIT | may read the source; basis of Trinkets Updated |
| Accessories (Wisp Forest) | MIT (LICENSE file checked 2026-12-06; ADR-0018 still says "custom licence" – outdated) | may read the source; not used as library (needs owo-lib, second slot system next to Trinkets) |
| Curios API (TheIllusiveC4) | LGPL-3.0-or-later, NeoForge only | public information only, no code copied; idea: slot popups at the armour slots |
| Artifacts (ochotonida/florensie, Fabric + NeoForge) | MIT (code; asset licence not stated separately) | may read the code; ideas for effects; **no textures/models** (asset licence unclear) |

All textures and models are our own, in vanilla pixel style. Vanilla textures are only referenced by id, never
copied.

## 3. Proposed scope of 0.1.0 (pending section 9)
- **Slots** (Q1, Q2): head piece, necklace, two rings – Trinkets slots, shown as hover popups at the armour slots
  like True Backpacks' back slot:

  | Accessory | Trinkets slot | Popup at | Note |
  |-----------|---------------|----------|------|
  | Head piece (circlet/crown) | `head/hat` | helmet slot | separate from the helmet |
  | Necklace | `chest/necklace` | chestplate slot | same popup as the backpack (`chest/back`, owned by True Backpacks) |
  | Ring 1 | `hand/ring` | Trinkets "hand" group slot | position checked with a CI screenshot in A1 |
  | Ring 2 | `offhand/ring` | offhand slot | |

- **Items** (Q3, Q4): jewellery from vanilla materials – a few rings, necklaces and head pieces, each with one small
  bonus based on vanilla attributes (proposal in section 4).
- **Getting them** (Q5): crafted at the crafting table from vanilla materials.
- **Visible on the player** (Q7): necklace and head piece rendered with Trinkets' data-driven render definition
  (like the worn backpack); rings not rendered (too small).
- **Rules:** server-authoritative; an item gives its bonus only while it sits in its slot; death like normal items
  (Trinkets `drop_rule` default = follows keepInventory) (Q9).
- **Settings** in the True settings screen (e.g. show necklace / head piece on the player).

Not in 0.1.0 (later, Q11): special items with active abilities, loot-only artifacts, belt/glove/face slots,
enchantments for accessories.

## 4. Proposed items and bonuses (Q3, Q4 – values tunable)
Only vanilla attributes, so tooltips, other mods and commands understand them. Bonuses are small ("Vanilla++").

**Rings** (gold band + gem):
| Item | Bonus |
|------|-------|
| Diamond ring | +1 attack damage |
| Emerald ring | +1 luck (better loot tables, fishing) |
| Amethyst ring | +10 % mining speed (`block_break_speed`) |
| Redstone ring | +10 % attack speed |
| Lapis ring | +0.5 block reach (`block_interaction_range`) |

**Necklaces** (chain + pendant):
| Item | Bonus |
|------|-------|
| Golden heart necklace | +2 max health (one heart) |
| Iron shield necklace | +1 armour |
| Prismarine necklace | +50 % oxygen (`oxygen_bonus`), faster swimming (`water_movement_efficiency`) |
| Blaze necklace | burns shorter (`burning_time` −30 %) |
| Netherite necklace | +10 % knockback resistance |

**Head pieces:**
| Item | Bonus |
|------|-------|
| Golden circlet | +1 luck |
| Diamond crown | +1 armour toughness |
| Feather circlet | −30 % fall damage (`fall_damage_multiplier`) |

## 5. Technical outline (development decision, ADR when implemented)
- **Trinkets Updated** (MIT) as in ADR-0018, bundled jar-in-jar (`trinkets_version` in `minecraft/gradle.properties`;
  Fabric Loader keeps one copy when several mods bundle it). Own entity file
  `data/trinkets/entities/true_accessories.json` enabling `head/hat`, `chest/necklace`, `hand/ring`,
  `offhand/ring` for players; item tags `trinkets:<group>/<slot>` for our items. **Never touch `chest/back`**
  (True Backpacks).
- Bonuses as **attribute modifiers applied while equipped** – exact Trinkets Updated hook (item component vs.
  equip/unequip events) is checked against the real 26.3 jar with the `api-dump.yml` workflow before coding.
- Worn rendering via Trinkets' data-driven render definitions (`assets/true_accessories/trinkets/*.json`).
- Datagen for recipes, tags, models and language files; client/server split as usual.

## 6. Interaction with other mods
- **True Backpacks:** shares the `chest` popup (back slot + necklace). True Backpacks keeps slot ids equal to list
  positions after Trinkets rebuilds the inventory menu (`SlotIndices`) – more Trinkets slots must not break its side
  panel. Checked in the combined run; any needed change is a **request** to the True Backpacks chat.
- **True Combat:** no change; accessory bonuses (attack damage/speed) also apply to its combos via vanilla attributes.
- **True ModMenu:** added as `localRuntime` for the combined test run.
- **True HUD:** no module planned.
- **True Core:** no change planned.

## 7. Packages (draft)
| # | Content | Owner check |
|---|---------|-------------|
| A1 | Mod skeleton, Trinkets slots (head/necklace/2 rings), first test item per slot, popups at the armour slots, tests | slots appear at the right places, backpack slot still works |
| A2 | All items with textures, bonuses while worn, tooltips, crafting recipes | craft, wear, check bonuses |
| A3 | Worn rendering (necklace, head piece), settings | look in third person (with backpack and sheathed weapon) |
| A4 | Icon, benchmark, CHANGELOG, internal release 0.1.0 (owner's go) | final check |

## 8. Tests
Unit tests (bonus table, no duplicate bonus), server game tests (equip/unequip adds/removes the modifier, death drop,
bonus gone after removing), client game test that enters a world, opens the inventory, hovers the armour slots with
real simulated input and dumps a screenshot (as True Backpacks does).

## 9. Open questions for the owner (with recommendation)
1. **Which slots?** Recommendation: head piece (`head/hat`), necklace, two rings. Alternatives: also a face slot
   (glasses/masks), belt, gloves – later if wanted.
2. **How many rings?** Recommendation: **2** (one per hand). Alternative: 1 or 4.
3. **What kind of items?** Recommendation: **jewellery from vanilla materials with one small bonus each** (section 4).
   Alternative: few unique "artifacts" with special effects (like the Artifacts mod) – could come later.
4. **Bonuses:** is the list in section 4 okay (items, kind and size of the bonuses)? Recommendation: start with it,
   fine-tune values at the end.
5. **How do you get them?** Recommendation: **crafting table** (fits the other True mods). Alternatives: only
   found in chests (loot), or both.
6. **Same ring twice:** do two identical rings stack? Recommendation: **no** – only one counts; two different rings
   both count.
7. **Visible on the player:** Recommendation: necklace and head piece visible, rings not; head piece hidden while a
   helmet is worn (setting to change it). Alternative: always visible / never visible.
8. **Durability and enchanting:** Recommendation: no durability, not enchantable in 0.1.0.
9. **Death:** Recommendation: drops like normal items (follows keepInventory), like the backpack.
10. **Licence:** Recommendation: **All-Rights-Reserved like True Backpacks/HUD/Timber** (no GPL code is used).
11. **Later ideas** (not in 0.1.0): special abilities (e.g. night vision crown), loot-only items, more slots –
    collect now or decide later? Recommendation: decide after 0.1.0.
