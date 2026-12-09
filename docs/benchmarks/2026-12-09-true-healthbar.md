# True HealthBar performance check – 2026-12-09

Package HB4. Target (`docs/PERFORMANCE_STANDARDS.md`): client frame time ≤ +5 %; no per-frame allocations where
avoidable.

## Measurements
| Setup | Median per frame | p95 | Frames |
|-------|------------------|-----|--------|
| 24 zombies with bars always shown (health text "14 / 20"), damage numbers for all hits (4 hits per second), one boss bar in the Royal frame with the boss head | **0.287 ms** | 0.592 ms | 198 |
| Default setup (bar of the looked-at mob, own numbers, no boss bar) | **0.052 ms** | 0.116 ms | 231 |

Measured: time True HealthBar spends per frame (`FrameTimer`: world bars extract + submit, damage numbers,
boss-bar HUD element including the head, plus the per-tick work), client game test on GitHub-hosted
`ubuntu-latest`, xvfb with software rendering. Source: CI run
[48414579118](https://github.com/chillo187/MavenMC/actions/runs/48414579118), log lines
`[benchmark] True HealthBar per frame`.

## Interpretation
- Default use costs about 0.05 ms per frame – about 0.3 % of a 60-FPS frame (16.7 ms).
- The heavy scene stays below 0.3 ms median (about 1.7 % of a 60-FPS frame); line of sight is computed every
  4 ticks per entity, not per frame.
- The client game test fails if the median of the heavy scene exceeds 2 ms (generous guard for shared CI).

## Limitations
- GPU time is not included (bars, numbers and the head picture are drawn by the game with the rest of the frame).
- Shared CI runners vary by about ×2; not measured on a real gaming PC – re-measure with the launcher builds.
