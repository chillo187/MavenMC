# True Monsters – status
_Owned by the True Monsters chat. Only that chat edits this file._

**Current:** 0.1.0 in development. M1: mod skeleton and the first monster, the Magma Monitor (working name, concept
"Feuerwaran") with model, textures, glow, animations, bite, fire breath, particles and spawn egg; M1b (owner feedback
2026-12-13: always aggressive), M1c (rebuilt model, new animations, tooling `tools/monsters/monsterkit.py`) and M1d
(owner: "model is good, rework the textures" - texture copied from the concept sheet, eyes with pupils, block claws;
79 cuboids) – owner check pending.
Not released.

## Requests to other chats
- (none)

## Notes for other chats
- No mixins. Shared files: one `include`, one modmenu `localRuntime` line, one client game test matrix line.

## History
- 2026-12-12: chat started; spec `docs/specs/TRUE_MONSTERS.md`; M1 built (generator `tools/monsters/`), merged.
- 2026-12-13: M1b after the owner's first look: aggressive, concept-like texture, new legs and walk cycle.
- 2026-12-13: M1c after the owner's second look ("too blocky"): model, texture and animations rebuilt; monsterkit.
- 2026-12-13: M1d after the owner's third look ("model good, textures not"): lava veins read from the concept sheet's
  side, front and back views (`magma_monitor_concept.json`), eye with slit pupil and glint, plain block claws.
