# True Perspective – status
_Owned by the True Perspective chat (handover name "True Third Person"). Only that chat edits this file._

**Current (2026-12-10):** 0.1.0 and 0.2.0 complete and accepted by the owner. 0.2.0 is prepared as a CurseForge
**beta** (owner uploads it, exception to "releases only when all mods and the launcher are done"; page in
`docs/curseforge/`). Release check green: alone, with Sodium + Iris, with a shader pack.

Shared mixin targets: `Minecraft.startAttack`, `Minecraft.startUseItem` and `KeyboardInput.tick` with True Combat,
`LivingEntityRenderer.submit` with True HealthBar. Optional hook into True HealthBar's `EntityTracker.pick` (method name
and parameters must stay; the client game test notices a change).

Not covered by automated tests: swimming, gliding, bow in the new views (checked by the owner 2026-12-10).

## Requests to other chats
- (none)

## History
- 2026-12-09: chat started. Owner: five views on F5 (vanilla three, free camera like Better Third Person, shoulder
  camera like Shoulder Surfing Reloaded), semi-transparent character near the camera like Leawind's Third Person, view
  name on every change. Name True Perspective (a foreign "True Third Person" exists on CurseForge). Spec approved.
- 2026-12-09: P1 + P2 built with unit tests and a client game test (real keys: F5 cycle and names, side switch, attack
  and block placing under the crosshair, walking, wall).
- 2026-12-10: P1 + P2 owner check OK. P3 + P4 built; client game test with True Combat, True HealthBar and True Backpacks:
  orbit, walking, roll, attack, riding, health bar target, fading with equipment.
- 2026-12-10: owner: "Funktioniert perfekt" for P3 + P4. P5 done: icon (traced from the vanilla ender eye), changelog,
  benchmark (up to about 0.04 ms per frame). Owner wants elytra flight without any thrust and a turning speed for mounts as 0.2.0.
- 2026-12-10: spec for 0.2.0 approved, F1 + F2 built. Client game test with a real glide: roll, looping, curve, keys, views
  4 and 5, level vanilla views, landing. Not tested automatically: fireworks during a manoeuvre, foreign servers.
- 2026-12-10: owner: elytra flight accepted. Mount steering rebuilt after his check: W forward, A/D turn, free look, also
  in first person and Shoulder Surfing, pigs and striders included. Client game test with real keys: direction while
  looking around (client and server), turning, 90° limit, walk/sprint, pig. Not tested automatically: camel, strider,
  foreign servers. New mixin targets: `LivingEntity.travelRidden`, `LocalPlayer.sendChanges`.
- 2026-12-10: owner decision: every mod chat maintains its own whiteboard card and ROADMAP line (rule in `README.md`).
- 2026-12-10: owner: mount steering fine, only A/D in Free Third Person too slow; the same steering for ghasts. Turning
  doubled in that view, happy ghast added (F3) with client game test in three views (direction, climbing, turning, server).
- 2026-12-10: owner: view name in the cyan of the True mod icons (`#22D3EE`) instead of white.
- 2026-12-10: owner: ghast controls like Better Happy Ghast Controls. Built: keeps its height, jump climbs, sneak sinks, twice
  sneak gets off, sprint, stops at once; four settings. Client game test in four views with real keys; riding added to the
  benchmark. Not tested automatically: several riders on one ghast, foreign servers. New mixin target: `HappyGhast.getRiddenInput`.
- 2026-12-10: owner accepted mount steering and ghast flight ("check"). 0.2.0 closed.
- 2026-12-10: owner: CurseForge beta for True Perspective and True ModMenu; Sodium, Iris and a shader pack always in the combined run. Release check (`minecraft/releasecheck`) added and green; CurseForge texts and logos in `docs/curseforge/`.
