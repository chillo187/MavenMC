# True Accessories – specification (draft)

_Status: **approved by the owner 2026-12-06** (decisions in sections 9 and 10). Values are fine-tuned at the end._
_Owned by the True Accessories chat (see `docs/status/README.md`)._

## 1. Goal
Jewellery and accessories in extra equipment slots – head piece, glasses, necklace, an elytra slot, two rings,
belt and gloves – that fit the vanilla look and give small, readable bonuses. Mod id `true_accessories`, Java
package `net.mavenmc.accessories`, folder `minecraft/mods/accessories`.

## 2. References and licences (checked 2026-12-06)
| Mod | Licence | How we may use it |
|-----|---------|-------------------|
| Trinkets Updated (Patbox fork of Trinkets, Fabric + NeoForge, 26.3) | MIT | **our slot library** (already bundled by True Backpacks, ADR-0018); source, wiki and test mod may be read |
| Trinkets (original, emilyploszaj) | MIT | may read the source; basis of Trinkets Updated |
| Accessories (Wisp Forest) | MIT (LICENSE file checked 2026-12-06; ADR-0018 still says "custom licence" – outdated) | may read the source; not used as library (needs owo-lib, second slot system next to Trinkets) |
| Curios API (TheIllusiveC4) | LGPL-3.0-or-later, NeoForge only | public information only, no code copied; idea: slot popups at the armour slots |
| Artifacts (ochotonida/florensie, Fabric + NeoForge) | MIT (code; asset licence not stated separately) | may read the code; ideas for effects and loot; **no textures/models** (asset licence unclear) |

All textures and models are our own, in vanilla pixel style. Vanilla textures are only referenced by id, never
copied.

## 3. Scope of 0.1.0 (owner decisions 2026-12-06)
- **Slots** – Trinkets slots, shown as hover popups at the armour slots like True Backpacks' back slot:

  | Accessory | Trinkets slot | Popup at | Note |
  |-----------|---------------|----------|------|
  | Head piece (circlet/crown) | `head/hat` | helmet slot | separate from the helmet |
  | Glasses | `head/face` | helmet slot | |
  | Necklace | `chest/necklace` | chestplate slot | same popup as the backpack (`chest/back`, owned by True Backpacks) |
  | Elytra | `chest/elytra` (own slot) | chestplate slot | vanilla elytra (Q12) |
  | Ring (main hand) | `hand/ring` | Trinkets "hand" group slot | one ring per hand (Q2) |
  | Ring (off hand) | `offhand/ring` | offhand slot | |
  | Gloves | `hand/glove` (Q13) | Trinkets "hand" group slot | |
  | Belt | `legs/belt` | leggings slot | |
  | Shoes | `feet/shoes` | boots slot | added 2026-12-06 (Q17) |

  Exact popup positions of the hand groups are checked with a CI screenshot in A1.
- **Items:** jewellery from vanilla materials, each with one small bonus from vanilla attributes (section 4;
  values approved as a start, fine-tuned at the end). Artifacts with special abilities come later (Q3).
- **Getting them:** **found in chests** (loot tables of vanilla structures, Q15). Craftable pieces will be named by
  the owner later.
- **Stacking:** every equipped ring counts, also the same ring twice (Q6) – each slot uses its own modifier id.
- **No durability loss, no enchanting** (Q8).
- **Visible on the player:** necklace and head piece rendered with Trinkets' data-driven render definition; rings,
  glasses, gloves and belt per Q14. Settings (True settings screen): necklace visible on/off, head piece visible
  on/off, head piece visible while a helmet is worn on/off (Q7).
- **Death:** drops like normal items, stays with keepInventory – like the backpack (Trinkets `drop_rule` default)
  (Q9).
- **Licence:** All-Rights-Reserved, like True Backpacks/HUD/Timber (Q10).

Not in 0.1.0 (decided after 0.1.0, Q11): artifacts with active abilities, more slots, crafting recipes (owner
names them).

## 4. Items and bonuses (values tunable; Q14 for the new slots)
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

**Glasses (proposal, Q14):**
| Item | Bonus |
|------|-------|
| Diving goggles | +100 % mining speed under water (`submerged_mining_speed`) |
| Miner's goggles | +10 % mining speed (`block_break_speed`) |
| Copper monocle | +0.5 entity reach (`entity_interaction_range`) |

**Belts (proposal, Q14):**
| Item | Bonus |
|------|-------|
| Leather belt | step up full blocks (`step_height` +0.4) |
| Rabbit-hide belt | +10 % jump strength |
| Golden belt | +5 % movement speed |
| Iron belt | +1 armour |

**Gloves (proposal, Q14):**
| Item | Bonus |
|------|-------|
| Leather gloves | +5 % attack speed |
| Iron gauntlets | +0.5 attack knockback |
| Climber's gloves | +10 % mining speed |

**Shoes (feet slot, ideas from Artifacts, Q17/Q18):**
| Item | Bonus |
|------|-------|
| Rabbit-foot shoes | +10 % jump strength, −20 % fall damage |
| Flippers | faster swimming (`water_movement_efficiency` +0.5) |
| Running shoes | +5 % movement speed, step up full blocks |
| Steadfast spikes | +20 % knockback and explosion knockback resistance |

**Extra necklace (idea from Artifacts, Q18):** Shrinking charm – the wearer is 25 % smaller (`scale`).

**Elytra slot:** the vanilla elytra (no bonus of its own; flying as vanilla, Q12).

## 5. Technical outline (development decision, ADR when implemented)
- **Trinkets Updated** (MIT) as in ADR-0018, bundled jar-in-jar (`trinkets_version` in `minecraft/gradle.properties`;
  Fabric Loader keeps one copy when several mods bundle it). Own entity file
  `data/trinkets/entities/true_accessories.json` enabling our slots for players; item tags
  `trinkets:<group>/<slot>` for our items (and `minecraft:elytra` for `chest/elytra`). **Never touch `chest/back`**
  (True Backpacks).
- Bonuses as **attribute modifiers applied while equipped**, one modifier id per slot (so two identical rings
  stack). The exact Trinkets Updated hook (item component vs. equip/unequip events) and its glider support (elytra
  flight from a trinket slot, worn elytra rendering) are checked against the real 26.3 jar with the `api-dump.yml`
  workflow before coding.
- Items unbreakable (no `max_damage`), enchantability 0, not accepted by the anvil/enchanting table.
- Loot via Fabric's loot table events (inject pools into vanilla chest loot tables), no replaced vanilla tables.
- **Slot sidebar (owner request 2026-12-07, replaces the hover popups and their mixins):** Trinkets Updated's
  `flat_sidebar` layout, selected on client start (`TrinketsConfig.uiStyle`, then
  `TrinketsClient.updateSlotVisualHandlers()` – no API, checked against the bundled jar). A small button on the
  player preview (`AccessorySidebar`) folds the sidebar out and in; two client mixins hide the sidebar frame and
  deactivate the Trinkets slots while it is folded in. Empty slots show their name on hover (`showSlotTooltip`);
  "Toggle Visibility" buttons via Trinkets' server option `equipmentHiding` (set on server start). The sidebar sits
  left of the inventory like True Backpacks' side panel – see the status file.
- **Tooltip (owner request 2026-12-07, Artifacts style):** name, "Slot: Ring" (gold/yellow), one grey sentence per
  bonus ("Increases Attack Damage by 1"), "True Accessories" in blue italics. Trinkets' item lines are off
  (`showItemTooltip`) and the attribute modifiers are hidden in the item component (`Display.hidden()`).
- **Ruby** (Q21–Q23): ruby, block of ruby, ruby ore, deepslate ruby ore with emerald's block properties, loot
  (Fortune, Silk Touch), iron pickaxe, biomes (the ten vanilla emerald biomes), heights and vein size
  (`worldgen/feature` + `placed_feature` copied from vanilla `ore_emerald`). Ore models draw vanilla stone/deepslate
  by id plus a ruby overlay. Textures from the RUBY! pack by MoonPlay Team (owner decision, credited in
  `docs/THIRD_PARTY_NOTICES.md`). No recipes yet. Common `c:` tags (gems, ores, storage blocks).
- Worn rendering via Trinkets' data-driven render definitions (`assets/true_accessories/trinkets/*.json`);
  visibility settings read on the client.
- Datagen for tags, models, loot and language files; client/server split as usual.

## 6. Interaction with other mods
- **True Backpacks:** shares the `chest` popup (back slot + necklace + elytra). Backpack and elytra both sit on the
  back and will overlap (like sheathed weapons). True Backpacks keeps slot ids equal to list positions after
  Trinkets rebuilds the inventory menu (`SlotIndices`) – more Trinkets slots must not break its side panel. Checked
  in the combined run; any needed change is a **request** to the True Backpacks chat.
- **True Combat:** no change; accessory bonuses (attack damage/speed) also apply to its combos via vanilla attributes.
- **True ModMenu:** added as `localRuntime` for the combined test run.
- **True HUD:** no module planned.
- **True Core:** no change planned.

## 7. Packages (draft)
| # | Content | Owner check |
|---|---------|-------------|
| A1 | Mod skeleton, all Trinkets slots, popups at the armour slots, elytra in its slot (flying), first test item per slot, tests | slots appear at the right places, backpack slot and side panel still work, fly with chestplate + elytra |
| A2 | All items with textures, bonuses while worn (rings stack), tooltips, unbreakable/not enchantable | wear, check bonuses |
| A3 | Chest loot in vanilla structures | find items in chests |
| A4 | Worn rendering (necklace, head piece, elytra), settings (visibility, head piece with helmet) | look in third person (with backpack and sheathed weapon) |
| A5 | Icon, benchmark, CHANGELOG, internal release 0.1.0 (owner's go) | final check |

## 8. Tests
Unit tests (bonus table, modifier ids per slot), server game tests (equip/unequip adds/removes the modifier, two
identical rings stack, death drop, loot tables contain our pools), client game test that enters a world, opens the
inventory, hovers the armour slots with real simulated input and dumps a screenshot (as True Backpacks does).

## 9. Owner decisions 2026-12-06
1. Slots: head, glasses, necklace, elytra slot, 2 rings, belt, gloves.
2. One ring per hand.
3. Artifacts with special abilities later; the proposed jewellery and values are fine for now.
4. Bonus list okay for now.
5. Found in chests; the owner names craftable pieces separately later.
6. Every equipped ring counts – the same ring twice counts twice.
7. Necklace and head piece visible; settings: necklace on/off, head piece on/off, head piece with helmet on/off.
8. Unbreakable, not enchantable.
9. Drops like normal items, stays with keepInventory (like the backpack).
10. All-Rights-Reserved.
11. Later ideas decided after 0.1.0.

## 10. Owner decisions 2026-12-06 (follow-up)
12. Elytra slot: vanilla elytra in an extra slot (chestplate + elytra together), vanilla durability and repair,
    visible on the back (overlaps with the backpack).
13. Gloves: one slot for a pair (`hand/glove`).
14. Items for glasses, belt and gloves as proposed in section 4; glasses visible, gloves/belt/rings not rendered;
    glasses get an on/off setting like the necklace.
15. Loot as proposed: simple pieces (leather, iron, copper, gold) in mineshafts, dungeons, villages, desert/jungle
    temples, shipwrecks; valuable pieces (diamond, emerald, netherite, blaze, prismarine) in strongholds, ancient
    cities, bastions, end cities, underwater ruins; at most one piece per chest, 5–15 % chance; chests only.
16. Identical rings stack (two diamond rings = +2 attack damage), as decided in Q6.

## 11. Owner decisions 2026-12-06 (inspiration from Artifacts and Jewelry)
Artifacts (MIT) – ideas and code may be read, own textures; Jewelry (RPG Series) – All Rights Reserved, ideas only.

17. New feet slot (`feet/shoes`, popup at the boots slot): yes.
18. New attribute-only items now (package A2b): rabbit-foot shoes, flippers, running shoes, steadfast spikes, shrinking
    charm.
19. Artifacts-style special abilities (night vision goggles, flame pendant, double jump, magnet, …): maybe later.
20. Owner idea: ruby gem with ruby ore; stamina bonus jewellery for True Combat.
21. Ruby: yes – textures from the RUBY! pack by MoonPlay Team (owner: reused by many mods for years).
22. Ruby works like emerald (rarity, position, mining).
23. No crafting recipes yet (also none for ruby ↔ block of ruby).
24. Stamina: request to True Combat for stamina attributes (see the status file).
25. Popup slots open in one direction only (left) so the slot tooltip does not cover them.
26. Icons other than rings and necklaces redrawn in Artifacts + vanilla style.
27. (2026-12-07) Redrawn icons still not good enough: icons may be copied from other mods – now taken from Artifacts
    (MIT), ToolBelt (BSD-3-Clause) and Mythic Metals Decorations (MIT), see `tools/accessories/third_party/NOTICE.md`.
    Display names follow the icons: feather circlet → "Feather Hat", copper monocle → "Copper Goggles" (ids unchanged).
28. (2026-12-07) Block of ruby looks like the emerald block in red (the RUBY! pack's block texture).
29. (2026-12-07) Slots in a fold-out sidebar (button on the player preview) instead of hover popups; slot names on
    hover; "Toggle Visibility" buttons (function comes from Trinkets, details later).
30. (2026-12-07) Tooltip in the style of Artifacts.
31. (2026-12-07) Sidebar exactly like the Accessories mod: separate one-column panel with a gap left of the inventory,
    open button with the Accessories figure icon on the player preview, visibility button (5x5, top-right corner) on
    every slot at all times; GUI sprites copied from Accessories (MIT).
32. (2026-12-07) Belts drawn after the owner's examples: a belt rolled into a ring seen from above, buckle in front
    (`tools/accessories/gen_belts.py`); Utility Belt and ToolBelt icons no longer used.
33. (2026-12-07) Tooltip bonuses as vanilla attribute lines like armour ("+1 Armor Toughness", blue).
34. (2026-12-07) Open button: only the Accessories figure icon (8x8, no button frame), lit only while hovered.
35. (2026-12-07) A3 chest loot (`AccessoryLoot`): one extra pool per chest, at most one accessory per chest.
    Simple tier (10 %): amethyst/redstone/lapis rings, golden heart and iron shield necklaces, golden circlet,
    feather hat, miner's goggles, copper goggles, all belts, all gloves, rabbit-foot and running shoes – in
    mineshafts, dungeons, desert/jungle temples, shipwrecks and village weaponsmith/armorer/toolsmith/temple/tannery.
    Valuable tier (12 %): diamond and emerald rings, prismarine/blaze/netherite necklaces, shrinking charm, diamond
    crown, diving goggles, flippers, steadfast spikes – in strongholds, ancient cities, bastions, end cities and
    underwater ruins. Values to be fine-tuned with the owner.
36. (2026-12-07) Open button stays lit while the sidebar is open, grey only when folded in.
37. (2026-12-07) Worn models from Artifacts (owner: "take the Artifacts models"): necklaces (heart necklace in the gem
    colour of the icon, charm of shrinking), head pieces (Mythic Metals Decorations crowns on top of the head, angler's
    hat), goggles, gloves (wide/slim arms) and shoes; rings and belts are not drawn (Q14). Client settings in the True
    settings screen: necklaces, head pieces, head pieces over a helmet (Q7), goggles, gloves, shoes – all on by
    default. Hiding a single slot for everyone stays the visibility button in the sidebar.
39. (2026-12-07) Stamina (owner: existing pieces, suggested values): emerald ring +10 max stamina
    (`true_combat:max_stamina`, points of the 100-point wheel, start 25), running shoes +15 % stamina regeneration
    (`true_combat:stamina_regen`). Optional: the bonuses are added after all mods have registered their attributes
    (`DefaultItemComponentEvents`) and only when True Combat is installed; the tooltip shows them only then.
40. (2026-12-08) Special abilities from Artifacts (owner list; logic and default values ported from Artifacts, MIT),
    in packages S1–S4: **S1** renames so that name, look and effect match – Feather Hat → Angler's Hat (+1 Luck of
    the Sea, +1 Lure), Climber's Gloves → Digging Claws (stone pickaxe tier, +30 % mining speed), Golden Heart
    Necklace → Panic Necklace (Speed I 8 s after damage, 2 s cooldown, original red look); Miner's Goggles night
    vision, Diving Goggles 30 s water breathing refilled above water, Rabbit-Foot Shoes double jump. **S2** new
    pieces: Rooted Boots, Kitty Slippers, Strider Shoes, Pickaxe Heater, Golden Hook, Withered Bracelet, Fire
    Gauntlet, Universal Attractor, Obsidian Skull, Antidote Vessel, Thorn Pendant, Charm of Sinking, Novelty and
    Plastic Drinking Hat, Cowboy Hat. **S3** Everlasting Beef and Eternal Steak. **S4** Mimic in underground
    campsites like Artifacts.
41. (2026-12-09) S2 done: values as Artifacts' defaults (thorns 50 % 2–6 damage, wither II 8 s at 30 %, fire 8 s,
    obsidian skull 30 s fire resistance / 60 s cooldown, antidote max 5 s, magnet range 5, golden hook +50 % XP,
    cowboy hat +40 % mount speed, drinking hats eating ×1.5 / drinking ×2.5, rooted boots +1 food per 10 s on grass).
    Charm of Sinking and Strider Shoes built with vanilla means (water_movement_efficiency, submerged_mining_speed,
    canStandOnFluid) instead of Artifacts' Expandability dependency. Belt charms are drawn (own setting); plain belts
    stay invisible. Loot: drinking hats, cowboy hat, golden hook, kitty slippers, rooted boots simple tier, the rest
    valuable.
42. (2026-12-09) The sidebar opens with a 20x18 ring button 2 px right of the recipe book button, drawn in the recipe
    book button's frame style with the Emerald Ring icon (owner request; replaces the figure icon from decision 34).
43. (2026-12-09) S3 Everlasting Beef / Eternal Steak as Artifacts' defaults: raw / cooked beef food, never used up,
    15 s cooldown, not stackable, no durability. Found: 1/500 when a player kills a cow or mooshroom (steak if the
    animal burns), village butcher chests 5 %, one entry in both accessory chest pools; beef cooks into the steak
    (furnace, smoker, campfire).
44. (2026-12-09) S4 Mimic and underground campsites ported from Artifacts with its defaults: Mimic 60 health, 5
    damage, 10 XP, dormant until a player comes close or hits it, immune to arrows while resting, drops one accessory
    (or the everlasting beef). Campsites: 40 tries per chunk, 1 in 10 kept, y -60 to 40, flat floor under a low
    ceiling, all overworld biomes; campfire, bed or barrels, crafting station, furnace and a chest – a Mimic in 30 %,
    a trapped chest over TNT in 12.5 %. Campsite chest: Artifacts' loot plus one accessory with 15 %. Left out:
    Artifacts' chest textures from Quark/Lootr, wooden chests of other mods and the "minimalist campsite" option.
45. (2026-12-09, owner) The Mimic stays a chest until a player tries to open it (right click) or hits it – no waking
    by coming close and no touch damage while resting (differs from Artifacts). Its resting state is synced so True
    HealthBar can hide the bar until it wakes (request in the status file). Own spawn egg texture in the vanilla 26.x
    egg style (oak-chest egg with lid seam, teeth and latch).
46. (2026-12-09, owner) S5, four pieces with Artifacts effects: Vampire Fangs (head; the Vampiric Glove's effect: heal
    20 % of melee damage dealt, at most 6 per hit; own model), Lucky Charm (necklace with a four-leaf clover; the Lucky
    Scarf's +1 Fortune; own model), Crystal Heart (worn as a necklace instead of Artifacts' belt charm; +10 max health,
    5 hearts – above the earlier one-heart limit by owner decision) and Snowshoes (walk on powder snow, +30 % speed
    on snow; Artifacts model). Snowshoes in the simple chest tier, the others valuable.
47. (2026-12-10, owner) Right click with an accessory in the hand puts it on like vanilla armor: first free slot of its
    kind (rings: right, then left hand), otherwise it swaps with the first slot holding a different item; nothing
    happens when the same item is already worn there.
48. (2026-12-10, owner) The Universal Attractor is named Universal Magnet (German already "Universalmagnet"); the item
    id `universal_attractor` stays so worn and stored pieces are kept.
38. (2026-12-07) Own slot `chest/elytra` named "Elytra" / "Elytren" with an elytra outline icon instead of Trinkets'
    `chest/cape` ("Cape" did not fit; owner feedback). Trinkets' cape slot is left to other mods.
