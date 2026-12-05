# True Weapons – status
_Owned by the True Weapons chat. Only that chat edits this file (see `docs/status/README.md`)._

**Current:** spec approved 2026-12-05 (`docs/specs/TRUE_WEAPONS.md`); W1 done in CI (64 melee weapons, stats,
True Combat types, placeholder models), waiting for the owner's check. Balancing at the end (W5).

## Requests to other chats
- **True Combat chat:** add Epic Fight's axe combos (`axe_auto1`, `axe_auto2`, `axe_dash`, `axe_airslash`) with
  swing data to True Combat (`tools/epicfight/regen.sh`), and let `tools/epicfight/weapon_types.py` write True
  Weapons' battle axe, hammer and club types (third argument). Ready change on branch
  `request/true-combat-axe-animations` (rebase onto `main`, re-run `regen.sh`; existing animations are unchanged).
  True Weapons' battle axe, hammer and club have no attack animation until this is in `main`.

## History
- 2026-12-05: spec approved by the owner (8 types × 8 materials, bow/longbow/crossbow in four tiers, 3D models
  Vanilla++, flat inventory icon, GPL-3.0-or-later, balancing at the end).
- 2026-12-05: W1 – mod `true_weapons` with 64 melee weapons (stats from the vanilla sword of the material,
  amethyst = diamond damage, 75 % durability), creative tab, en/de names, enchantable tags, True Combat
  connection by data (default component `true_combat:weapon` via its codec), game tests.
