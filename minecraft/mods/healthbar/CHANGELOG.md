# Changelog – True HealthBar

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions: SemVer + `+mc<minecraft>`.

## [0.1.0+mc26.3] – complete 2026-12-10, not released
### Added
- Client-only; works on vanilla servers. Settings in the True settings screen and on key H (three tabs with live
  preview: Health bars, Damage numbers, Boss bars; the screen pauses the game), command `/truehealthbar`.
- Health bars above mobs and players in the world, shrinking with distance, never visible through walls:
  14 looks after YDM's MobHealthBar (bars, heart rows, big single heart emptying sideways or downwards),
  health text off / "14 / 20" / percent, and "40x" next to the big heart of types 8 and 9; name instead of the
  vanilla name tag; lost health drains behind the bar.
- When bars show: looked at, recently hurt, angry at you, or always; range; hostile, passive, pets, players, yourself;
  block list (Ender Dragon, Wither and the True Weapons training dummy by default). Armor stands never get a bar.
- Damage numbers like luavixen's Damage Numbers: own hits by default, optionally others' hits, damage on you,
  healing on you and on others; size and colours for small, medium, big hits and healing. In singleplayer the real
  damage of a hit is shown, also beyond the remaining health. Three number fonts (Vanilla, Blocky, Outline);
  decimals can be switched off.
- Boss bars: size, height, health text, name on/off and name colour, bar colour (Auto keeps the vanilla colour of
  each bar). Styles: Vanilla, Immortal and Nameless Guardian (EEEAB's Mobs: Custom Bossbars), and nine own frames –
  Ender, Inferno, Abyss, Netherite, Ancient, Tempest (in the style of L_Ender's Cataclysm), Royal, Blood Moon,
  Arcane. Optional boss head set into a socket in the middle of the bar.
- Mini-boss bars (option, off by default): Warden, Elder Guardian and Ravager (list editable) get a boss bar in
  the chosen style while you fight them.
- Hook for other mods: Fabric entrypoint `true_healthbar:hide` (`Predicate<LivingEntity>`) hides bar and numbers of
  an entity (used by True Accessories for a resting Mimic).
