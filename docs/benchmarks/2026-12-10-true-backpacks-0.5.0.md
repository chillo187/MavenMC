# True Backpacks performance check – 2026-12-10 (0.5.0, designs D1/D2)

New hot path of 0.5.0: the design unlock check for the "Backpack unlocked!" toast, measured in the server game test
`benchmarkPickup` (GitHub-hosted `ubuntu-latest`, CI run
[48425550604](https://github.com/chillo187/MavenMC/actions/runs/48425550604), log lines `[benchmark] True Backpacks`).

## Measurements
| Hot path | When it runs | Cost |
|----------|--------------|------|
| Design unlock check (`DesignNotifier.check`, 15 designs from statistics and counters) | once per second per player | **42.2 µs** per player |
| Pickup check (unchanged code, same run) | per picked-up item | 15.2 µs |
| Magnet off / on with 61 items (unchanged code, same run) | every 2 ticks per player | 0.26 µs / 28.4 µs |

Not measured separately (negligible by construction):
- Challenge hooks (use-block/use-entity events, two observe-only advancement-trigger mixins): one comparison per
  interaction; noted interactions are resolved once at the end of the tick (empty list: one check).
- Animated End Crystal: three item models instead of one, only for players wearing that design.
- Toast: drawn by the vanilla toast manager while visible (5 s).

## Interpretation
- 42 µs per player and second is about 0.004 % of one second of server ticks (20 × 50 ms). The cost is mostly summing
  the "logs mined" statistic over all log blocks; it does not grow with the world.
- Guard in the game test (shared CI): unlock check < 1 ms.

## Limitations
- Shared CI runners (the pickup value differs by ×2 from the 0.4.0 run on another runner); not measured on a gaming PC.
