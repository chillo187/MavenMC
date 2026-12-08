# True Weapons – status
_Owned by the True Weapons chat. Only that chat edits this file (see `docs/status/README.md`)._

**Current:** 0.1.0 complete (2026-12-06; club removed 2026-12-07, W1–W5 checked by the owner, balancing kept as is); not released –
published together with all True mods. Open for the owner: credits for the ranged/hit-marker sources (owner collects
them at the end). Open request: Epic Fight Extra animations (True Combat chat).

## Requests to other chats
- **True Combat chat (2026-12-08, owner approved):** port Epic Fight's weapon attributes **armor negation** and
  **impact** (stagger/stun of the target) – today only `max_targets` (Epic Fight's max strikes) is used, so e.g. katana
  and tachi feel almost the same. Epic Fight's values (checked in Epic Fight's data and
  `EpicFightItemCapabilityPresets`, iron): dagger armor negation 10, impact 0.7; uchigatana impact 0.6; tachi and
  longsword impact 2.0; greatsword impact 3.6; spear one-handed armor negation 12 / impact 2.3, two-handed 0 / 1.6;
  axe per tier armor negation 0 + 10/tier, impact 0.7 + 0.3/tier (`setTierValues`); Epic Fight Extra's great tachi
  armor negation 30, impact 2.6. Suggested: `armor_negation` and `impact` fields in the weapon type (per hand style
  where Epic Fight has one/two-hand values). True Weapons then sets battle axe = Epic Fight's axe values; for the
  hammer Epic Fight has no values (would be the owner's call).
  Swing sounds (request below): Epic Fight's presets use `WHOOSH` (default), `WHOOSH_SMALL` (dagger), `WHOOSH_BIG`
  (greatsword), `WHOOSH_ROD` (spear) and hit sounds `BLADE_HIT`, wood `BLUNT_HIT`, stone `BLUNT_HIT_HARD`.
- **True Combat chat (2026-12-08, owner request):** the tachi (True Combat's type `true_combat:tachi`, also used by
  all True Weapons tachis) should go on the **back** with R, not on the belt – at the hip its blade reaches into
  the ground. Please set `"sheath": "back"` in `weapon_type/tachi.json` (and check its back position like the
  greatsword's).
- **True Combat chat (2026-12-08, owner question "why do weapons have no swing/hit sounds?"):** True Combat plays
  no sound when an attack swings (the plan lists "sounds" per attack, `docs/specs/TRUE_COMBAT_SYSTEM_PLAN.md`, not
  implemented yet). Please add a swing sound per attack (e.g. a `sound` field in the weapon type's attacks, defaults per
  type: light whoosh for dagger/sword/katana, heavier for greatsword/battle axe/hammer – Epic Fight's swing sounds
  are covered by the owner's permission) and check that hits still play vanilla's hit sounds (strong/weak/crit/
  sweep). True Weapons then sets the sounds for battle axe and hammer.
- **True Combat chat (2026-12-07):** `efx_weapon_types.py` writes no stances for True Weapons' types (WEAPONS has no
  STANCES entry), so battle axe and hammer keep the plain `ef_idle`/`ef_walk`/`ef_run` poses. If Epic Fight Extra has
  matching living motions (axe / one-handed hammer), please add them to the tool; True Weapons then regenerates.
- **True Combat chat (2026-12-06, owner question "what happens to a sheathed weapon on death?"):** checked in the
  code (`TrueCombat` ALLOW_DEATH → `SheathServer.beforeDeath`): the weapons go back into the inventory just before
  death and drop with it (keepInventory: they stay), so nothing is lost. Please add a game test for this (death with
  a sheathed weapon → item dropped / kept with keepInventory) and check two edge cases: (1) a totem of undying saves
  the player – ALLOW_DEATH already ran, so the weapon is unsheathed into the inventory although the player lives;
  (2) keepInventory with a full inventory – `give()` drops the weapon on the ground instead of keeping it.
- **True Combat chat (2026-12-06, owner approved):** Epic Fight Extra (epicfightx 1.2.2, NeoForge 1.21.1; the owner
  has the permission, the jar stays with the owner) for smoother combat animations. Findings: same biped skeleton as
  Epic Fight (no `Coord` joint), so `tools/epicfight/ef_to_pal.py` should read it; animations are baked at 30
  keyframes/s (e.g. `longsword_auto1` 43 keyframes vs. 5 in Epic Fight, `greatsword_auto1` 61) – that is why they
  look smoother; 5-hit combos (`*_auto1`–`_auto5`) for all weapon types incl. `axe_*` (True Weapons' battle axe,
  hammer, club); per-attack trail windows in `combat/data/*.json`; first-person animations in `*/pov/`; bow and
  crossbow animations (aim/shot up/mid/down, crossbow reload, hold/jump). Requested: evaluate and port the
  smoother animations and the 5-hit combos; later the bow/crossbow animations (see also epicfight_extra_bow_restore:
  bows were held in the wrong direction in EFX; keep the arrow visible in the hand while drawing).
- Done: ranged weapons on the back with R and greatsword back position (requested 2026-12-06): True Combat chat,
  in `main` with commit c0ed3ad; owner check OK.
- Done: club removed from the weapon-type tools and the guide (True Combat chat, commit 0116357).
- Done: axe combos request: True Combat chat merged them 2026-12-05 (commit 1214c40); True Weapons' battle
  axe, hammer and club types regenerated with `tools/epicfight/weapon_types.py` (unchanged, already matching).

## History
- 2026-12-05: spec approved by the owner (8 types × 8 materials, bow/longbow/crossbow in four tiers, 3D models
  Vanilla++, flat inventory icon, GPL-3.0-or-later, balancing at the end).
- 2026-12-05: W1 – mod `true_weapons` with 64 melee weapons (stats from the vanilla sword of the material,
  amethyst = diamond damage, 75 % durability), creative tab, en/de names, enchantable tags, True Combat
  connection by data (default component `true_combat:weapon` via its codec), game tests.
- 2026-12-05: W1 checked by the owner (OK). Axe combos request done (True Combat 1214c40).
- 2026-12-05: W2 – own 3D models for all 8 types (`tools/weapons/shapes.py`), pixel textures painted per material
  (one pixel per model unit), flat 16×16 inventory icons rendered from the same shapes, `minecraft:select` on
  `display_context` (gui = flat icon, everything else = 3D). Hand transforms = True Combat's test weapons − 45° z,
  grip-to-tip length normalized to the vanilla sprite, so hit boxes and trails keep matching.
- 2026-12-05: owner: use the existing models, not own ones. W2 redone: Epic Fight's models/textures for dagger,
  katana (uchigatana), tachi, longsword, greatsword (permission checked by the owner, covers True Weapons); Basic
  Weapons (GPL-3.0) for hammer and club; own sprite for the battle axe (neither has one); copper/amethyst and the
  katana's materials recoloured from the iron textures. Credits in the mod's `CREDITS.md`.
- 2026-12-05: owner check of W2: looks right except sizes. Club ~30 % larger (mace transforms × 1.1), hammer as
  large as the vanilla mace (`item/handheld_mace` transforms), battle axe double-bitted and 15 % larger.
- 2026-12-05: owner: battle axe must look like his reference (double-bitted axe with flared bits). Redrawn as own
  pixel art after that reference (`tools/weapons/sprites.py`); club and battle axe handles 2 px (~15 %) longer in
  the hand (32×32 hand texture, inventory keeps the 16×16 sprite).
- 2026-12-05: battle axe replaced by Simple Battleaxes (CodenameAwesome, permission obtained by the owner; credits
  are collected by the owner at the end). Gold recoloured warmer, netherite in the vanilla netherite axe colours
  (head and handle); no handle extension for the axe (already long).
- 2026-12-06: owner check: club held further back (hand transforms moved 3.5 units along the handle). Owner rule: test commands always start all True mods (`:mods:modmenu:runClient`), added to CLAUDE.md on his request.
- 2026-12-06: W3 – bamboo/blaze/breeze bows and crossbows, longbows in all four tiers (stick bow/crossbow = vanilla).
  Arrow damage ×1.0/1.15/1.3/1.5 (set on the created arrow, base 2.0), durability 384/500/700/1000 (crossbow
  465/600/850/1200); longbow 1.5× draw time, +25 % arrow speed and damage, larger in the hand. Looks: vanilla
  models with a constant tint per tier (placeholder, no files copied).
- 2026-12-06: W3 concept approved by the owner. Looks: Extra Bows (MIT) frames recoloured per tier (bamboo from
  iron, blaze from golden, breeze from diamond; blaze/breeze restrung), Extra Bows 3D item definitions (3D arrow in
  the hand, ammo overlays incl. multishot; the 3D crossbow needs Ewan Howell's Better Bows files we do not have, so
  crossbows show the 2D overlays), longbow = Longbow mod design with tier recolours. Mechanics: longbow 2.25× draw
  time, +50 % arrow speed, 0.25 spread, +25 % damage; zoom for our bows (longbow over its longer draw), charged-
  crossbow arm pose and first-person hands via client mixins (vanilla checks `Items.BOW`/`Items.CROSSBOW` there –
  found with a temporary diagnostics branch `ci/weapons-diag`, not merged). Mobs with tiered bows: not planned.
- 2026-12-06: owner check of W3: bows and crossbows fine; longbow flat in the hand and too large in first person;
  charged crossbow arrow misplaced in F5 (our 2D ammo overlay had no crossbow transforms). With Ewan Howell's
  Better Bows (owner provided, permission covered): crossbows in the hands are Better Bows' 3D crossbow with our tier
  textures (same layout as Extra Bows 3D's frame/stock), 3D ammo incl. multishot; inventory keeps the flat
  composite. Longbow: 2D arrow removed in the hands, 3D arrow added (moved like the Longbow mod's arrow); 1.3×
  only in third person.
- 2026-12-06: owner check: longbow still flat (its display came from Extra Bows 3D's string model, z scale 0) →
  hand view now frame with depth + flat string + 3D arrow. Owner wants the crossbow string flat like vanilla → tier
  crossbows use Extra Bows 3D's tree as designed (flat string layer, 3D ammo in the hands). Vanilla crossbow (stick
  tier) gets the same 3D ammo via an `assets/minecraft/items/crossbow.json` override (inventory unchanged).
  Temporary branch `ci/weapons-diag` (javap dump of vanilla classes, found the hardcoded bow/crossbow checks) – delete
  after owner approval. Next: W4 recipes.
- 2026-12-06: owner check: longbow gaps where the 2D arrow was removed → those pixels now continue the bow (wood,
  grip, string). Vanilla crossbow in the hands = Extra Bows 3D crossbow with Better Bows' vanilla-coloured frame and
  stock (flat string like ours). New: hit markers for ranged weapons (owner request), modelled on Tfarcenim's
  HitMarker (CC0, texture and sound reused): server sends `true_weapons:hitmarker` to the shooter when a projectile
  damages (white) or kills (red) a living entity; client draws it over the crosshair for 1 s (0.5 s since owner check 2026-12-06) and plays the sound.
  Obsolete branches (`ci/weapons-diag`, merged feature branches) to be deleted by the owner (owner approved;
  branch deletion is blocked for Claude in this environment).
- 2026-12-06: W4 – 74 recipes (56 melee crafting, 8 netherite smithing, 10 ranged) with recipe-book unlocks,
  generated by `tools/weapons/generate_recipes.py`; game test checks every weapon has a recipe and the katana shape.
- 2026-12-06: W5 started (owner: W4 OK). Game tests for the hit-marker decision (only the shooter's projectiles,
  not melee/self) and a hit-marker benchmark (`docs/benchmarks/2026-12-06-true-weapons.md`: 0.064 µs per damage
  event); changelog and mod description for 0.1.0. Open: balancing values (owner), credits (owner, at the end).
- 2026-12-06: owner: balancing OK as is. Hit marker 0.5 s instead of 1 s. New (owner request): training dummy –
  own look (MmmMmmMmmMmm's licence forbids reusing its code in a competing mod and its assets without permission;
  owner chose an own look): creative tab only, no recipe, no armour; red hurt flash and wobble on hits, rising damage
  numbers and DPS above it (server sends `true_weapons:dummy_hit` to tracking players), never dies (health refilled),
  removed by a sneaking creative punch or /kill; hit markers only for projectiles as before. Texture drawn in
  `tools/weapons/dummy.py`. Owner check: the dummy is now solid (no walking through it).
- 2026-12-06: owner check OK (solid dummy, ranged weapons on the back, greatsword position). W5 done – True
  Weapons 0.1.0 complete, not released.
- 2026-12-07: owner: remove the club completely. Removed the type (`WeaponKind.CLUB`, weapon type
  `true_weapons:club`), its 8 items with models, textures, recipes, recipe unlocks, names and tags, and the club-only
  generator code (longer handle, grip shift); now 56 melee weapons (7 types × 8 materials). Hammer (also Basic
  Weapons) unchanged.
- 2026-12-07: owner: thicker 3D hammer head and a 3D mace like Awesome 3D Mace (Lupin/luavixen, owner has the
  permission; mod uploaded). Vanilla mace: the mod's in-hand model via an `assets/minecraft/items/mace.json` override
  (no mixin; inventory, frame and ground stay flat). Hammer (all 8 materials): same build in the hands – the mace's
  handle elements with the hammer sprite (Basic Weapons' hammer has the vanilla mace's handle pixels), no top spike,
  a head with the heavy-core texture recoloured to the material's head colours; inventory stays flat. Owner check:
  far too large – hammer head now 9×6×6 (the flat hammer head's size, only thicker) and both in-hand models at 75 %
  of the mod's display scale. Owner: head size perfect, handle about 20 % too short – model now at 90 %, head
  elements shrunk back to 75 %, display translation scaled so the hand holds the same point of the handle.
- 2026-12-07: owner check of the 3D sizes OK. Battle axe and hammer regenerated with
  `tools/epicfight/efx_weapon_types.py` (True Combat's request): Epic Fight Extra's axe moveset for the battle axe and
  the one-handed hammer moveset for the hammer (5-hit combos, dash, air); True Combat's own types unchanged by the
  run. Owner decision: item attack speeds follow the animations – battle axe 0.9 (was 1.0), hammer 0.8 (was 0.9).
- 2026-12-08: owner rules: proposals only from Epic Fight (base) and its extension mods, own ideas labelled
  "EIGENER VORSCHLAG" (CLAUDE.md); special arrows and extra weapons later; enchantments belong to a separate mod
  (True Enchantments). Odachi not wanted (too close to tachi/katana).
  Credits for Awesome 3D Mace: owner adds them at the end.
