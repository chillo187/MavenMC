# Connecting weapons to True Combat (guide for True Weapons and other mods)

True Combat decides how a held item attacks by its **weapon type**. A weapon mod (True Weapons or any other
mod or data pack) connects its items by giving them a weapon type. It needs no code dependency on True Combat:
everything below is data.

## 1. Give an item a weapon type
True Combat looks for the type in this order (first match wins):

1. **Item component** `true_combat:weapon` – `{"type": "true_combat:katana"}`. Best for single items and
   commands (`/give @s iron_sword[true_combat:weapon={type:"true_combat:greatsword"}]`).
2. **Item tag** `#<namespace>:weapon_type/<name>` of a registered type, e.g.
   `data/true_combat/tags/item/weapon_type/spear.json`. Best for a whole family of items. A mod adds its own
   items to True Combat's tags with `"required": false` entries, so the tag still loads without the mod.
3. **Item id** (setting `weaponTypesByName`, on by default): items of other mods whose id ends in
   `_<type name>` (`mymod:steel_katana` → `katana`). Vanilla items never match this way.
4. An **empty main hand** uses `true_combat:fists`.

Built-in types: `sword` (all `#minecraft:swords` and the mace), `fists`, `greatsword`, `longsword`, `dagger`,
`katana`, `tachi`, `spear` (all vanilla spears), `trident`. Axes are tools, not weapons (owner decision).

**Permanent names:** weapon type ids, the component id and tag paths are part of the save and network format
once released (COMPATIBILITY_POLICY) – new types get new ids instead of renaming old ones.

## 2. Add a new weapon type
A weapon type is a JSON file in a data pack: `data/<namespace>/true_combat/weapon_type/<name>.json`. It is
loaded on the server and sent to the clients. Only `combo` is required; all other fields have defaults.

| Field | Meaning | Default |
|-------|---------|---------|
| `combo` | list of 1–8 attacks, played in order while tapping attack | – |
| `combo_window` | ticks after an attack in which the next tap continues the combo | 10 |
| `attack_speed` | attack speed the animations are made for (Epic Fight's basis attack speed) | 1.6 |
| `two_handed` | the off hand is ignored | false |
| `reach` | reach of the fallback hit area (attacks without swing data) | 3.0 |
| `max_targets` | targets one hit window can hit | 1 |
| `collider` | hit box along the weapon: `count`, `size` (half size), `center` (blocks, joint space, −z = along the blade) | sword box |
| `dash` / `air` | attack while sprinting / while jumping up | none |
| `stance` | `idle`, `walk`, `run`, `sneak` animations while the weapon is held | vanilla poses |
| `guard` | `animation`, `hit`, `break`, `break_time`: guard on the use key | no guard |
| `dual` | moveset when the off hand holds a weapon of the same type (`combo`, `dash`, `air`, `stance`, `max_targets`, `guard`) | none |
| `sheath` | where the weapon hangs when sheathed with R: `hip` or `back` | `hip` |
| `trail` | weapon trail: `begin`, `end` (blocks, joint space), `color` [r, g, b], `lifetime` (ticks), `interpolations` | no trail |

One **attack** has these fields:

| Field | Meaning | Default |
|-------|---------|---------|
| `animation` | player animation id (Player Animation Library, `assets/<ns>/player_animations/`) | – |
| `transition` | seconds the animation blends in | 0.1 |
| `recovery` | seconds until the attack is over (walking and the next attack wait until then) | 0.5 |
| `attack_speed` | attack speed this animation is made for | the type's |
| `speed_factor` | how strongly the attack speed changes the playback speed (Epic Fight: 0.5 for dash and air) | 1.0 |
| `damage` | multiplier on the vanilla attack damage | 1.0 |
| `phases` | hit windows: `from`, `to` (seconds), `joints` (`tool_r`, `tool_l`, `torso`, `shoulder_r`), `hand` (`main`/`off`), optional `collider` | one window in the middle |
| `shape`, `angle` | fallback hit area if the animation has no swing data | horizontal, 60° |

The easiest start is to copy a built-in type (`minecraft/mods/combat/src/main/resources/data/true_combat/true_combat/weapon_type/`)
and change its values, e.g. a heavier katana with `"damage": 1.2` and `"max_targets": 2`.

## 3. Animations and swing data
- Built-in attacks reuse Epic Fight's animations (`true_combat:ef_*`, ADR-0015). A new weapon type can combine
  them freely – that is the recommended way for True Weapons.
- Precise hit boxes, root motion (the step into an attack) and weapon trails need **swing data** for the
  animation (`true_combat/swings/epicfight.json`, written by `tools/epicfight/ef_to_pal.py`, ADR-0017). An attack
  with an animation that has no swing data still works: it hits with the fallback area (`shape`, `angle`,
  `reach`), has no root motion and no trail.
- Own animations (new files in `player_animations/`) are possible; swing data for them needs a converter run or
  a new tool – plan that with development first.

## 4. Checklist for a weapon mod
1. Items get a type via tag or component (section 1); test with `/truecombat testkit` as reference.
2. New types only when the built-in ones do not fit; keep ids stable.
3. If the weapon model is much longer or shorter than the reference weapon, adjust `collider` and `trail` so hits
   and trails match the blade.
4. Run the game tests and look at the weapon on the animation bench (`bench/**` branches, `.github/bench-animations.txt`).
