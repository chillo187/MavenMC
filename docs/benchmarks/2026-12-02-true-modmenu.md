# True ModMenu performance check – 2026-12-02

Package 2.7. Spec target: opening the mods screen with 200 installed mods takes < 100 ms on a mid-range PC.

## Measurements
| What | Setup | Result |
|------|-------|--------|
| Mods screen open time (catalog snapshot + all widgets, without first frame) | Client game test, GitHub-hosted `ubuntu-latest`, xvfb, 55 mods (Fabric API modules, loader, Minecraft, Java, True Core, True ModMenu, test mod) | median **1 ms** (5 runs: 0, 1, 1, 1, 1 ms) |
| Search + filter + sort over 200 mods | Unit test `ModQueryScalingTest`, same runner | < 10 ms per search (guard), typically well below 1 ms |

Source: CI run [46923001662](https://github.com/chillo187/MavenMC/actions/runs/46923001662), log line
`[benchmark] Mods screen open time with 55 mods`.

## Interpretation
- The work is linear in the number of mods; with 55 mods the screen builds in about 1 ms, so 200 mods stay
  far below the 100 ms budget. Icons are loaded lazily per visible row and freed on close.
- The client game test fails if the median exceeds 500 ms (generous guard for shared CI machines).

## Limitations
- No real 200-mod installation was measured; the 200-mod figure is covered by the scaling unit test of the
  search logic plus the linear catalog snapshot. Re-measure with a real large modpack in Phase 6.
- Frame time while the screen is open is not measured yet.
