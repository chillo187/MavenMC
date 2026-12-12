# Changelog – True HUD

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions: SemVer + `+mc<minecraft>`.

## [0.2.0+mc26.3] – 2026-12-12 (internal)
### Changed
- Armor HUD in the reference layout: main hand, helmet, chestplate and a quiver with all arrows left of the
  hotbar; off hand, leggings and boots right of it; empty slots as black outlines (config v5 moves an Armor
  HUD still at the old default place).
- Fixed column width beside the hotbar: icons stay in place when a value gets three digits.

### Removed
- Separate Ammo HUD and Durability HUD (shown twice next to the new Armor HUD layout); config v6 drops them.

### Added
- Module API: `AmmoSource` via `HudModuleRegistrar.registerAmmoSource` – other mods add stacks that the Ammo
  HUD counts (request of True Backpacks: arrows and rockets in the worn backpack).
- Inspector after Jade: block / fluid / entity under the crosshair with icon, name, mod, health and armor;
  breaking progress, harvest tool, growth, redstone, note block, honey, jukebox, lectern, chiseled bookshelf,
  enchanting power, baby, villager profession, body armor; moves below boss bars.
- Pick-up Notifier after Pick Up Notifier: own pick-ups of items, experience and arrows bottom right with
  combine modes, display time, slide out and fade, background styles, rarity colour, amount styles, inventory
  total, hidden items, creative switch; Loot Journal ideas: pulse, "Various items", short numbers, tag and mod
  filters, hide common items.
- Optional server part (True HUD is now installed on both sides, still works on vanilla servers): container
  contents, entity effects, owner, growth / breeding time, next egg / scute, zombie villager cure time, and
  partial pick-ups the game does not report.
- Potion HUD style "Tiles with bars" after Status Effect Bars.
- API: `InspectorProvider` via `HudModuleRegistrar.registerInspectorProvider` – own Inspector lines.
- Server game tests on a dedicated server.

### Notes
- True HUD now has a server part: install it on the server too for container contents, entity data and
  partial pick-ups; everything else works on vanilla servers as before.
- Measured: all modules 0.077 ms, default modules 0.041 ms per frame (`docs/benchmarks/2026-12-12-true-hud.md`).

## [0.1.0+mc26.3] – 2026-12-04 (internal)
### Added
- Client-only, freely arrangeable HUD made of modules; works on vanilla servers.
- Armor HUD beside the hotbar (helmet/chest left, legs/boots right, or one column) with durability in
  percent, points or bar only; colour from green to red; low-durability warning blink.
- Potion HUD in three styles (icon + time, icon + name + time, framed with level); effects that end soon blink;
  the vanilla effect icons are hidden while it is shown (setting).
- Inventory HUD (27 slots, 9×3 or 3×9, normal or compact; hidden while an inventory is open).
- Ammo HUD (arrows by kind, fireworks for crossbows) as a row right of the hotbar, by default only with a
  bow or crossbow in hand.
- Durability HUD for the held tool left of the off-hand slot.
- Totem counter on the off-hand slot while a totem is held there.
- HUD editor (`/truehud edit` or settings button): darkened game with grid, drag with snapping (Shift = free),
  mouse wheel size, right-click reset, eye to show/hide, reset all.
- Global HUD size, per-module size, background and text colour stored per module.
- Module API for other mods (`TrueHudPlugin`, entrypoint `true_hud`; guide `docs/guides/TRUE_HUD_MODULES.md`).
- Settings in the unified True settings screen (True ModMenu); English and German translations.

### Requires
- True Core 0.2.0 (bundled); for the settings button True ModMenu 0.1.1.
