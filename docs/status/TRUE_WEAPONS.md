# True Weapons – status
_Owned by the True Weapons chat. Only that chat edits this file (see `docs/status/README.md`)._

**Current:** W1 checked by the owner 2026-12-05. W2 (own 3D models, material textures, flat inventory icons) done
in CI, waiting for the owner's check. Next: W3 ranged weapons. Balancing at the end (W5).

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
