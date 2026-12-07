# True HUD – status

_No active chat (True HUD chat, last 2026-12-06)._

**Current:** True HUD 0.1.0 released internally 2026-12-04 (working title True InventoryHUD). Spec
`docs/specs/TRUE_HUD.md`; module API for other mods in `docs/guides/TRUE_HUD_MODULES.md` (True Backpacks and
True Combat deliver their HUD modules through it). Uses True Core 0.2.0 `Setting.Action`.

**Done (in `main`, not yet released):** 0.2.0 – `AmmoSource` in the module API (request of True Backpacks): other
mods add stacks to the Ammo HUD count. Internal release together with the next True Backpacks release.

## Requests to other chats
- **To True Backpacks (2026-12-06):** `HudModuleRegistrar.registerAmmoSource(AmmoSource)` is available from
  True HUD 0.2.0 (in `main`). Register the worn backpack contents in `BackpackHudPlugin` and add
  `"breaks": {"true_hud": "<0.2.0"}` to `fabric.mod.json` (guide `docs/guides/TRUE_HUD_MODULES.md`).

## Notes for other chats
- HUD editor boxes now have the module's real size (`width`/`height`) even while `hasContent` is false; names
  of small boxes appear on hover. Modules should return their normal size from `width`/`height` also when
  they have nothing to show (True Combat's stamina wheel and dodge bars already do).

## History
- 2026-12-04: True HUD 0.1.0 released internally.
- 2026-12-06: request of True Backpacks taken over: `AmmoSource` API (0.2.0).
- 2026-12-07: owner report – True Combat's stamina/dodge placeholders overlapped near the crosshair in the editor;
  editor boxes now use the real module size, names on hover.
