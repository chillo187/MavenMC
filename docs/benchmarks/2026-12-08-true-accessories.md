# True Accessories performance check – 2026-12-08

Package A5. Measured in the server game test `benchmarkWornAccessories` (GitHub-hosted `ubuntu-latest`, CI run
[48023527907](https://github.com/chillo187/MavenMC/actions/runs/48023527907), log line `[benchmark] True Accessories`;
True Combat loaded, so the stamina bonuses are included).

## Method
Mock server player; both states warmed up, then measured alternately in 5 blocks of 1,000 player ticks each;
median per block, median of the blocks reported.

## Measurements
| Hot path | When it runs | Cost |
|----------|--------------|------|
| Player tick with all 9 slots filled (crown, goggles, necklace, 2 rings, gloves, belt, shoes, elytra) | every tick per player | 51.69 µs vs 48.99 µs empty: **+2.7 µs** |
| Putting a piece on or taking it off (Trinkets recomputes the modifiers) | once per change | **+23 µs** |

Not measured separately (negligible by construction):
- Chest loot: one extra loot pool per listed vanilla chest table, added once while loading data.
- Tooltip: a few text lines when hovering an accessory.
- Worn models: one small model per worn piece and player (Trinkets renderer API), the pose wrapper is reused
  (no allocation per frame).

## Interpretation
- A tick has 50 ms; +2.7 µs is about 0.005 % of it per player – far below the budget of +0.5 ms per tick.
- The game test fails if the tick overhead exceeds 0.5 ms (generous guard for shared CI).

## Limitations
- Shared CI runners vary by about ×2; not measured on a real gaming PC (re-measure with the launcher builds).
- Client frame time of the worn models is not measured (software rendering on CI is not representative).
