# Changelog – True Combat

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions: SemVer + `+mc<minecraft>`.

## [Unreleased]

## [0.9.0+mc26.3] – 2026-12-21 (first beta)
### Changed
- Weapons swing through grass, flowers and cobwebs only when an enemy stands behind them; otherwise these blocks
  are mined as in vanilla (a sword cuts cobwebs again).
- A left click on item frames, paintings, armor stands, boats and minecarts works as in vanilla again (it started an
  attack, so frames kept their item).
- The guard tooltip names the spear too (it can guard since 0.8.0).

## [0.8.0+mc26.3] – 2026-12-09 (internal)
### Changed
- **Stamina and dodge roll rework** (owner decision 2026-12-08): a roll always costs 20 stamina (one arrow; five on a
  full wheel), a blocked hit always 10; players start with 40 (two rolls). Exhaustion ends when one arrow is back.
- Default stamina display: **arrows** on dark tiles above the hunger bar with the roll key beside them; new client
  settings: show roll key, its side, arrow colour, sound and flash when an arrow is full. The display shows always by
  default.
- Acrobat now speeds up the stamina refill (+15 % per level).
- Jump attacks: the greatsword's hit window covers the slam; a jump attack right after jumping counts on the
  server too.
- Sprint (dash) attacks run their full step past the target and start where the client tapped (they often missed).

### Added
- Bow and crossbow animations: stances, aiming that follows the view up and down, shot, crossbow reload; bows and
  crossbows sit in the left hand while animated; vanilla first person.

### Removed
- Hunger mode of the roll (charges, cooldown, hunger cost, "no roll when hungry"), the armor weight penalty, the
  setting "stamina per roll", the enchantment Multi-Dodge and the roll charge bars.

## [0.7.0+mc26.3] – 2026-12-05 (internal)
Combat system phases C1–C6 (docs/specs/TRUE_COMBAT_SYSTEM_PLAN.md).

### Added
- **Weapon combos** after Epic Fight (animations and timings used with the Epic Fight team's permission): sword,
  fists, greatsword, longsword, dagger, katana, tachi, spear, trident; vanilla swords, the mace (sword combos, its
  vanilla smash attack after a fall stays) and all vanilla spears are assigned automatically. Weapon types are data
  (`data/<ns>/true_combat/weapon_type/`), items connect via component, tag or id (guide: TRUE_COMBAT_WEAPONS.md).
- Epic Fight's axe combos (`true_combat:ef_axe_*`, with swing data) for weapon mods; True Weapons uses them for its
  battle axe, hammer and club. Vanilla axes stay tools.
- Combat stances (hold, walk, run per weapon type) with bending arms and legs (Bendable Cuboids, recommended).
- Precise hits: Epic Fight's hit boxes swept along the recorded swing, several targets per swing, one durability
  point per target, weapons swing through grass and flowers, the attack steps forward (root motion).
- Dash attack (after sprinting), air attack (while jumping up), dual daggers and dual swords.
- **Guard** on the use key (sword, dual swords, greatsword, longsword, tachi, katana): blocks melee hits from the
  front for stamina, guard break stuns. No parrying.
- **Stamina** (Epic Fight values, armor weight) with a bar below the crosshair (True HUD module).
- Weapon slot on the body: R sheathes the weapon (belt or back) and draws it again; bare hands keep the combat fist
  combos.
- **Weapon trails** (Epic Fight's swing trail), switchable in the settings.
- Settings: weapon combos, weapon types by name, combat stances, guard, stamina values, first person view (weapon
  only / arms and weapon / vanilla), weapon trails.

### Changed
- Weapon attacks use Epic Fight Extra's animations (smoother, 5-hit combos, new dash and air attacks) with its
  timings, hit windows and speeds; multi-hit attacks deal per-hit damage (phase `damage`). Epic Fight's attacks stay
  available (`true_combat:ef_*`).
- Roll key is now left Alt (was R); rolls cost stamina by default (setting: stamina or hunger with charges).
- The roll uses Epic Fight's roll animations with bending arms and legs: a forward roll turned into the roll
  direction (also sideways), a backward roll when rolling back; 0.63 s like Epic Fight.

### Requires
- True Core 0.3.0 and the Player Animation Library (both bundled). Recommended on clients: Bendable Cuboids 2.1.0
  (the MavenMC Launcher installs it). Client and server both need True Combat.

## [0.1.0+mc26.3] – 2026-12-04 (internal)
### Added
- One mod for new combat mechanics; every mechanic ("feature") can be switched on/off on its own.
- Feature **dodge roll**: press R (changeable) to roll about 3 blocks in the direction you are moving
  (forward, back, sideways, diagonal; forward without movement input). Half the distance in shallow water.
- Charges and cooldown: 1 roll, 4 s until it is back; more rolls refill one after another.
- Hunger cost per roll; no roll at 3 or fewer drumsticks (like sprinting); no roll in the air, while using an
  item, swimming, riding, gliding, flying or sleeping.
- Optional short invulnerability during the roll (off by default).
- Enchantments: **Multi-Dodge** (helmet, max II, +1 roll per level), **Acrobat** (chestplate and leggings,
  max III, +10 % recharge speed per level, both pieces add up), **Longfooted** (boots, max III, +1 block per
  level); enchanting table, books, villagers, loot. Based on three roll attributes other mods can use.
- Cooldown display below the crosshair (bars per roll; while recharging, always or off); with True HUD it is a
  module that can be moved and resized in the HUD editor.
- Roll sound and dust particles; quiet click when no roll is ready (setting).
- Roll animation: somersault in the roll direction with tucked arms and legs, visible to nearby players with
  the mod.
- Server-authoritative: the server checks every roll (conditions, charges, direction, timing).
- `/truecombat reload` for operators; settings in the unified True settings screen (True ModMenu);
  English and German translations.

### Requires
- True Core 0.3.0 (bundled). Client and server both need True Combat.
