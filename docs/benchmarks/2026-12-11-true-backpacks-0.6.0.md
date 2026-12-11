# True Backpacks performance check – 2026-12-11 (0.6.0, modules rework)

New hot paths of 0.6.0: the quiver's ammunition lookup and the quiver check for picked-up items, measured in the
server game tests `benchmarkQuiver` and `benchmarkPickup` (GitHub-hosted `ubuntu-latest`, CI run
[48815349733](https://github.com/chillo187/MavenMC/actions/runs/48815349733), log lines `[benchmark] True Backpacks`).

## Measurements
| Hot path | When it runs | Cost |
|----------|--------------|------|
| Quiver ammunition lookup (`Quiver.findAmmo`, chosen type first, 9 stacks) | per shot / bow draw check | **3.4 µs** |
| Quiver pickup check, item that is no arrow | per picked-up item | **0.36 µs** |
| Quiver pickup check, arrow into a full quiver (9 stacks) | per picked-up arrow | **8.9 µs** |
| Pickup into the backpack (unchanged code, same run) | per picked-up item | 12.1 µs |
| Magnet off / on with 50 items (module item instead of augment, same run) | every 2 ticks per player | 0.29 µs / 21.5 µs |
| Design unlock check (unchanged, same run) | once per second per player | 25.1 µs |

Not measured separately (client only, negligible by construction):
- Worn quiver / tool belt: one item model (quiver: one of four by fill level) plus up to two tool items per player.
- Installed tool belt: up to two tool items next to the backpack; placed backpacks draw them only when a tool belt is
  installed (synced once when it changes, nothing per tick).
- Wheel: drawn only while C is held (nine textured segments and up to nine items).

## Interpretation
- All new server paths stay in the low microseconds per event; none of them runs every tick.
- Guards in the game tests (shared CI): each quiver path < 1 ms, pickup < 1 ms, idle magnet < 0.05 ms, busy magnet < 2 ms.

## Limitations
- Shared CI runners, values vary by about ×2 between runs; not measured on a gaming PC.
