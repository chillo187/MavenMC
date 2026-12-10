# True HUD – status

_Active chat: True HUD chat (2026-12-10)._

**Current:** True HUD 0.1.0 released internally 2026-12-04 (working title True InventoryHUD). Spec
`docs/specs/TRUE_HUD.md`; module API for other mods in `docs/guides/TRUE_HUD_MODULES.md` (True Backpacks and
True Combat deliver their HUD modules through it). Uses True Core 0.2.0 `Setting.Action`.

**Done (in `main`, not yet released):** 0.2.0 – `AmmoSource` in the module API (request of True Backpacks): other
mods add stacks to the Ammo HUD count. Internal release together with the next True Backpacks release.

**In progress (2026-12-08):** design rework after the owner's reference screenshots – step 1 HUD (reference
layout, quiver, black outlines; in CI/owner check), step 2 own settings screen with icon tabs.

**In progress (2026-12-10):** Inspector (Jade) and Pick-up Notifier – spec `docs/specs/TRUE_HUD_INSPECTOR_PICKUPS.md`
approved; I1 (inspector basics) in `main`, waiting for the owner's check; I2, P1 and I3a (container contents, server part; True HUD now environment '*') in main (2026-12-10), I3b and I3c (partial pick-ups, cure / scute timers) in main (2026-12-10), P2 (Loot Journal ideas), potion style BARS (Status Effect Bars) and the InspectorProvider API in main (2026-12-10) – spec TRUE_HUD_INSPECTOR_PICKUPS complete; next: owner check, then release 0.2.0 (together with True Backpacks) or own settings screen.

## Requests to other chats
- **To True Backpacks (2026-12-06):** `HudModuleRegistrar.registerAmmoSource(AmmoSource)` is available from
  True HUD 0.2.0 (in `main`). Register the worn backpack contents in `BackpackHudPlugin` and add
  `"breaks": {"true_hud": "<0.2.0"}` to `fabric.mod.json` (guide `docs/guides/TRUE_HUD_MODULES.md`).

- **To True Combat (2026-12-07, owner report – check only, no change in True HUD):** the HUD editor shows two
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
