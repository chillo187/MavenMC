# True Weapons – status
_Owned by the True Weapons chat. Only that chat edits this file (see `docs/status/README.md`)._

**Current:** W2 redone 2026-12-05 with Epic Fight's and Basic Weapons' models and textures (owner decision),
waiting for the owner's check. Next: W3 ranged weapons. Balancing at the end (W5).

## Requests to other chats
- (none) – axe combos request done: True Combat chat merged them 2026-12-05 (commit 1214c40); True Weapons' battle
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
