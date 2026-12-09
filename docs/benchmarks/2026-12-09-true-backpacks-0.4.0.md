# True Backpacks performance check – 2026-12-09 (0.4.0, rework 2.0)

Package R5. Hot paths after rework 2.0, measured in the server game test `benchmarkPickup`
(GitHub-hosted `ubuntu-latest`, CI run [48304617794](https://github.com/chillo187/MavenMC/actions/runs/48304617794),
log line `[benchmark] True Backpacks`).

## Measurements
| Hot path | When it runs | Cost (worst case) |
|----------|--------------|-------------------|
| Pickup check (`BackpackPickup.insert`) | once per picked-up item while a backpack is worn | **31.8 µs** per item (full 54-slot backpack, no matching stack) |
| Magnet check, switched off or locked (`BackpackAugmentEffects.pullItems`) | every 2 ticks per player | **0.67 µs** per player |
| Magnet on, 61 item entities in range | every 2 ticks per player with the magnet on | **39.9 µs** per player |

Not measured separately (negligible by construction):
- Panda mission: one map entry per right-click on a panda with bamboo, resolved once at the end of the tick
  (empty map: one `isEmpty` check per tick).
- Tool belt: runs once when the player starts mining a block (scan of up to 54 slots).
- Name tag of placed backpacks: only the block the crosshair points at gets a tag; the name is synced once when it
  changes (block entity update packet with only the name).
- Screen drawing: rectangles and sprites only while the backpack screen is open.

## Interpretation
- A tick has 50 ms. The idle magnet check costs about 0.001 % of a tick per player; a busy magnet with 61 items
  about 0.04 % every second tick; a pickup about 0.06 % per item (CI runners vary by about ×2 – the 0.1.0 value
  was 17.2 µs on another runner, the code path is unchanged apart from the unlocked-slot limit).
- Guards in the game test (shared CI): pickup < 1 ms, idle magnet < 50 µs, busy magnet < 2 ms.

## Limitations
- Shared CI runners; not measured on a real gaming PC (re-measure with the launcher builds).
- Client frame time of the backpack screen and the name tag is not measured.
