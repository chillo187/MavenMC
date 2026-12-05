# Changelog – True Combat

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions: SemVer + `+mc<minecraft>`.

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
