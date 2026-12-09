# True Perspective – status
_Owned by the True Perspective chat (handover name "True Third Person"). Only that chat edits this file._

**Current (2026-12-10):** P1 + P2 accepted by the owner. P3 (free view) and P4 (semi-transparent character) built,
waiting for the owner's check. Next: P5 fine tuning, icon, benchmark, changelog.

Shared mixin targets: `Minecraft.startAttack`, `Minecraft.startUseItem` and `KeyboardInput.tick` with True Combat,
`LivingEntityRenderer.submit` with True HealthBar. Optional hook into True HealthBar's `EntityTracker.pick` (method name
and parameters must stay; the client game test notices a change).

Not covered by automated tests: swimming, gliding, bow in the new views (owner check).

## Requests to other chats
- **Main chat:** please add True Perspective (P1–P5, spec `docs/specs/TRUE_PERSPECTIVE.md`) to ROADMAP and whiteboard.

## History
- 2026-12-09: chat started. Owner: five views on F5 (vanilla three, free camera like Better Third Person, shoulder
  camera like Shoulder Surfing Reloaded), semi-transparent character near the camera like Leawind's Third Person, view
  name on every change. Name True Perspective (a foreign "True Third Person" exists on CurseForge). Spec approved.
- 2026-12-09: P1 + P2 built with unit tests and a client game test (real keys: F5 cycle and names, side switch, attack
  and block placing under the crosshair, walking, wall).
- 2026-12-10: P1 + P2 owner check OK. P3 + P4 built; client game test with True Combat, True HealthBar and True Backpacks:
  orbit, walking, roll, attack, riding, health bar target, fading with equipment.
