# True Timber performance check – 2026-12-02

Package 2.11. Spec target: tree scan of a 256-log tree < 1 ms was the initial estimate; measured values below.

## Measurements (server game test `bigTreeBenchmark`, GitHub-hosted `ubuntu-latest`)
| What | Setup | Result |
|------|-------|--------|
| Tree scan (logs + crown, neighbour separation, placed-log lookups) | 2x2 spruce, 100 logs, crown 6x6x4 | median **4.2 ms** (21 runs) |
| Full instant felling (scan, breaking 100 logs and the crown, drops, tool wear) | same tree | **10.6 ms** once |
| Mods screen with True Timber installed | client game test, 56 mods | median 1 ms (unchanged) |

Source: CI run [46972953344](https://github.com/chillo187/MavenMC/actions/runs/46972953344).

## Interpretation
- Work happens only when a player chops a log (and once per second while chopping, for the chopping-time
  rule, cached). A tick has 50 ms; felling a 100-log giant costs about a fifth of one tick, once.
- The initial "< 1 ms for 256 logs" estimate in the spec was too optimistic: the scan reads several thousand
  block states (crown search) and placed-log data per chunk. Still well within budget; possible later
  optimisation: cache the placed-log set per chunk during one scan.
- The game test fails if the scan takes > 20 ms or felling > 250 ms (guard for shared CI machines).

## Limitations
- Fall animation (display entities, network traffic) not measured yet; bounded by design (max 8 falling
  trees, 600 blocks each).
