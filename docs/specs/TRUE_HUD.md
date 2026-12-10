# Specification: True HUD (`true_hud`)

- **Status:** Implemented – True HUD 0.1.0 released internally 2026-12-04 (decisions in section 8). Working title was "True InventoryHUD".
- **Phase:** 2 (third mod)
- **Functional references (owner choice, licenses checked 2026-12-02):**
  - *InventoryHUD+* by DmitryLovin – "All rights reserved" (ARR). Only public information (mod page,
    screenshots, owner's observations) is used; no reading of its code or jars.
  - *Armor HUD* (BerdinskiyBear → uku → CubingXT fork) – MIT. Its source may be read; adapted code would keep
    the MIT notice. Expected need: none (the feature is small; we write our own).
  - Not used: *Simple Armor Hud* (LGPL-2.1 – copying would force LGPL, conflicts with ADR-0005).
- Owner mock-up "HUD-Konfigurator" (2026-12-02): free-floating modules, toggles per module, global HUD size.
- True HUD is an independent implementation.

## 1. Goal
Show important information directly in the game, without opening the inventory: one universal, freely
arrangeable HUD made of modules. **Special feature:** other mods (True Dodge, True Backpacks, …) add their own
HUD modules through a small API, so no mechanic needs its own hard-wired overlay.

## 2. Scope

### 2.1 MVP (version 0.1.0) – built-in modules
| # | Module | Content |
|---|--------|---------|
| H1 | Inventory HUD | the 27 main inventory slots with counts; layouts horizontal (9×3) / vertical (3×9); normal / compact size; hides while an inventory screen is open |
| H2 | Armor HUD | the four armor pieces with durability (percent, value or bar); colour green → yellow → red; warning blink below a threshold (default 10 %); default beside the hotbar (helmet/chest left, legs/boots right, like the reference), alternative one column |
| H4 | Potion HUD | active effects: icon, name + level, remaining time; option to hide the vanilla effect icons (top right) |
| H5 | Ammo HUD | arrows in the inventory by type (normal, spectral, tipped); fireworks for crossbows; option "only while holding bow/crossbow" |
| H6 | Durability HUD | durability of the held tool/weapon, warning when low |
| H8 | Totem counter | while a totem is in the off hand, the off-hand slot shows the total number of totems (owner idea 2026-12-03; fixed at the slot, can be switched off) |

### 2.2 MVP – editor, settings, API
| # | Feature | Notes |
|---|---------|-------|
| E1 | HUD editor | in-world screen: drag modules with the mouse, snap to edges/other modules, scale per module (50–200 %), reset per module and all |
| E2 | Stable positions | positions are stored relative to a screen corner/edge (anchor), so modules stay in place when the window size or GUI scale changes |
| E3 | Per-module style | on/off, background opacity, text colour |
| E4 | Global HUD size | one slider for all modules (owner mock-up: "HUD-Größe") |
| E5 | Hide rules | all modules hide with F1 (hidden HUD) and in spectator mode |
| E6 | Settings | toggles and options in the unified True settings screen (True ModMenu) and `config/true_hud.json`; button "Open HUD editor" |
| E7 | Module API | other mods register modules (id, name, default position, size, render, "has data"); they appear in the editor and the settings like built-in modules; optional – no hard dependency between mods |
| E7b | Ammo sources (0.2.0) | other mods add stacks to the Ammo HUD count (`AmmoSource`, request of True Backpacks 2026-12-06) |

### 2.3 Later (not in 0.1.0)
- **Backpack HUD** (free backpack slots) – delivered by True Backpacks through the API (E7).
- **Dodge HUD** (dodge roll ready / cooldown) – delivered by True Dodge through the API (E7).
- Profiles (e.g. "PvP" / "Building"), module groups, more colour themes.
- Not planned (owner decision 2026-12-02): coordinates, compass direction, clock.

## 3. Technical design
- **Client-only mod** (environment `client`). Works on vanilla servers and in singleplayer; a dedicated server
  never loads it. No server-side logic, no networking.
- **Rendering:** Fabric API HUD element registry (attach after vanilla layers, remove/replace the vanilla
  effect icons for H4). Exact 26.3 API taken from the real jar (api-dump workflow) – no Mixin expected.
- **Module model:** `HudModule` interface (id, translated name, preferred size, `render`, `isVisible`); layout
  (anchor, offset, scale) handled by the framework, not by the module. Values that need inventory scans (H1,
  H5) are recomputed once per tick, not per frame.
- **API (E7):** custom Fabric entrypoint `true_hud` in the other mod's `fabric.mod.json`; the API
  classes live in this mod in package `net.mavenmc.hud.api`. Other mods compile against it and list
  True HUD as *optional* (`suggests`), so they run without it. Not in True Core: today only this mod
  needs it (CLAUDE.md "core holds only what ≥ 2 mods need today"). The testmod gets an example module.
- **Config:** `ManagedConfig` from True Core for toggles/options; module layouts in the same file (map module
  id → anchor/offset/scale/style) so modules from other mods are stored too.
- **Editor:** own screen in this mod; opened from the True settings screen and with a client command.

## 4. Performance requirements
- All 5 built-in modules visible together: render time below 0.2 ms per frame on the CI machine
  (measured with a client benchmark; result in `docs/benchmarks/`).
- No allocations in the per-frame render path of the built-in modules; inventory scans once per tick.
- Disabled modules cost nothing.

## 5. Legal
- No InventoryHUD+ code, textures, texts or screenshots. Icons/items come from vanilla rendering.

## 6. Testing
- **Automated:** unit tests (anchor/position maths on window resize, snapping, ammo counting, config round-trip with module layouts); client game test enters a world, shows all
  modules, opens and closes the editor, takes a screenshot as CI artefact. No server game tests (client-only),
  but the dedicated-server check confirms the server does not need the mod.
- **Owner (visual):** each module, drag/scale in the editor, window resize, F1, effects, bow + arrows,
  multiplayer ping, combined run with True ModMenu.

## 7. Packages (after approval)
| # | Package |
|---|---------|
| 2.12 | Mod skeleton, config, module framework with anchors; Ping HUD H7 (first as Performance HUD) ✅ |
| 2.13 | Item modules H1, H2, H5, H6 ✅ (Equipment HUD H3 removed after the owner check) |
| 2.14 | Potion HUD H4 incl. hiding the vanilla effect icons ✅ |
| 2.15 | HUD editor E1–E4 + settings button / command ✅ (button needs the new `Action` setting of True Core 0.2.0) |
| 2.16 | Module API E7 (`TrueHudPlugin`, entrypoint `true_hud`) + example module (client game test mod) + guide `docs/guides/TRUE_HUD_MODULES.md` ✅. Modules from other mods are shown/hidden in the editor (eye), not in the settings list |
| 2.17 | Client game test, benchmark (`docs/benchmarks/2026-12-04-true-hud.md`), icon, CHANGELOG; 0.1.0 release ✅ |

## 8. Owner decisions (2026-12-02)
1. Name **True HUD**, mod id `true_hud`, Java package `net.mavenmc.hud`.
2. Editor opens from a button in the True settings and with the client command `/truehud edit`; no key binding.
3. Visible on first start: Armor and Potion HUD (Inventory HUD changed to off on 2026-12-03); all other modules off.
4. Backpack HUD and Dodge HUD come later with True Backpacks / True Dodge through the API.
5. Vanilla effect icons are hidden while the Potion HUD is on (setting can show them again).
6. No coordinates, compass direction or clock modules.
7. No FPS display (after the 2.12 check); the module only shows the ping on servers.
8. After the 2.13 check (2026-12-03): Equipment HUD removed (duplicate of the hotbar); Inventory HUD off at first;
   no dark background behind armor, ammo, durability and ping (only the Inventory HUD keeps one); Armor HUD
   beside the hotbar like the reference; HUD size default 100 % (config v2 resets pre-release test values).
9. After the 2.14 check (2026-12-03): Potion HUD styles "icon + time" (default), "icon + name + time",
   "framed with level"; Ammo HUD as one row right of the hotbar, Durability HUD left of the off-hand slot
   (no overlaps, config v3 moves saved places); totem counter on the off-hand slot (H8).
12. Owner check 2026-12-08: the separate Ammo HUD (H5) and Durability HUD (H6) are removed – the Armor HUD
    shows the held item and the quiver, so they appeared twice (config v6); fixed column width so values with
    three digits do not move the icons; quiver icon = the Minecraft quiver texture shown in the Minecraft Wiki
    (owner decision 2026-12-08, taken from the owner's screenshot).
11. Reference layout (owner 2026-12-08, screenshots of the reference mod): beside the hotbar left main hand,
    helmet, chestplate, quiver (total arrows incl. ammo sources); right off hand, leggings, boots; empty slots
    as black outlines (vanilla empty-slot sprites `minecraft:container/slot/*`, tinted black – owner decision
    2026-12-08). Next: own True HUD
    settings screen with icon tabs (owner choice: HUD first, then the settings screen).
10. After the 2.15 check (2026-12-03): Ping HUD removed (config v4); editor like the owner's mock-up: darkened
    game, dotted grid, coloured module boxes with name and an eye to show/hide, snapping to grid/edges/modules.

- 2026-12-10 (owner request): fourth Potion HUD style "BARS" after the mod Status Effect Bars (A5b84, LGPL-3.0): vanilla effect tiles, beneficial row above harmful row, filled from the right; a 1 px bar in the effect colour shows the remaining time against the longest duration seen since the effect started (the client does not know the start duration – same as Status Effect Bars); no bar for infinite and beacon effects. Bars in the inventory effect list (also part of Status Effect Bars) not built – would need a screen mixin.
