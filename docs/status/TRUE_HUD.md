# True HUD – status

_Active chat: True HUD chat (2026-12-10)._

**Current:** True HUD **0.2.0 released internally 2026-12-12** (owner approval): Inspector (Jade), Pick-up Notifier
(Pick Up Notifier + Loot Journal ideas), optional server part, potion style "tiles with bars", `AmmoSource` and
`InspectorProvider` APIs. Release check green (plain, Sodium + Iris, shaders), server game tests, benchmark
`docs/benchmarks/2026-12-12-true-hud.md`. No GitHub release / tag (repo is public; publishing needs the owner).
Specs `docs/specs/TRUE_HUD.md`, `docs/specs/TRUE_HUD_INSPECTOR_PICKUPS.md`; API guide `docs/guides/TRUE_HUD_MODULES.md`.

**CurseForge (owner 2026-12-19):** beta page prepared in `docs/curseforge/TRUE_HUD.md` + `true_hud_logo.png`; the owner
uploads it himself (jar only from the workflow "Release check", run 50544109463).

**Next (owner decides):** own True HUD settings screen with icon tabs (design rework step 2).
Inventory effect list stays vanilla (owner 2026-12-12). No other mods' names in visible texts (owner rule 2026-12-10).

## Requests to other chats
- **To True Backpacks (2026-12-06):** `HudModuleRegistrar.registerAmmoSource(AmmoSource)` is available from
  True HUD 0.2.0 (in `main`). Register the worn backpack contents in `BackpackHudPlugin` and add
  `"breaks": {"true_hud": "<0.2.0"}` to `fabric.mod.json` (guide `docs/guides/TRUE_HUD_MODULES.md`).

- **To True Combat (2026-12-07) – done:** True Combat removed the dodge module on 2026-12-08.
  Original note: the HUD editor shows two
  boxes for the dodge roll at the crosshair: "Stamina wheel" (`true_combat:stamina`) and "Dodge roll"
  (`true_combat:dodge`). The dodge module only draws charge bars when rolls cost hunger (`rollCost = HUNGER`,
  `DodgeIndicator.showsCharges()`); with the default `rollCost = STAMINA` it never has content, yet
  `DodgeHudPlugin` always registers it, so the editor lists a module that never shows anything. Suggestion:
  register the dodge module only in hunger mode, or merge it with the stamina module (owner decides).

## History
- 2026-12-04: True HUD 0.1.0 released internally.
- 2026-12-06: request of True Backpacks taken over: `AmmoSource` API (0.2.0).
- 2026-12-07: owner check of the duplicate dodge/stamina boxes: cause in True Combat (request above); an
  unrequested editor change was reverted.
- 2026-12-10: Inspector and Pick-up Notifier (I1–I3c, P1–P2), potion style with bars, InspectorProvider API.
- 2026-12-12: True HUD 0.2.0 released internally.
- 2026-12-19: CurseForge beta page and logo prepared (owner request).
