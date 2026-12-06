# True Backpacks performance check – 2026-12-06

Package B5. Hot paths of True Backpacks, measured in the server game test `benchmarkPickupAndPanel`
(GitHub-hosted `ubuntu-latest`, CI run [47663115339](https://github.com/chillo187/MavenMC/actions/runs/47663115339),
log line `[benchmark] True Backpacks`).

## Measurements
| Hot path | When it runs | Cost (worst case) |
|----------|--------------|-------------------|
| Pickup check (`BackpackPickup.insert`) | once per picked-up item while a backpack is worn | **17.2 µs** per item (full netherite backpack, 54 stacks, no matching stack) |
| Side panel read (`WornBackpackContainer`, 54 slots) | inventory menu sync, once per tick per player | **6.6 µs** per tick |

Not measured separately (negligible by construction):
- True HUD module: counts the used slots once per tick and only when the worn backpack's contents changed;
  `render` draws one item and one text.
- Worn render: one item model per player via Trinkets' render definition; the placed backpack is a normal block
  model (no block entity renderer).

## Interpretation
- A tick has 50 ms; the panel read is about 0.01 % of it per player, a pickup about 0.03 % per item.
- The pickup check copies the backpack contents once per picked-up item; it is fast enough because pickups are
  rare events. If needed later, a match test without copying can cut it further.
- The game test fails if a pickup takes over 1 ms or a panel read over 0.5 ms (generous guard for shared CI).

## Limitations
- Shared CI runners vary by about ×2; not measured on a real gaming PC (re-measure with the launcher builds).
- Client frame time of the panel drawing is not measured (a few rectangles per open inventory screen).
