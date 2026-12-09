# True Accessories performance check – 2026-12-09 (0.2.0)

Re-measurement for 0.2.0 (special abilities S1–S4, Mimic). Server game test `benchmarkWornAccessories` on
GitHub-hosted `ubuntu-latest`, CI run [48303111376](https://github.com/chillo187/MavenMC/actions/runs/48303111376),
log line `[benchmark] True Accessories`; True Combat loaded (stamina bonuses included). Previous check:
`2026-12-08-true-accessories.md`.

## Method
Mock server player. Each measured tick = vanilla player tick + the per-player ability tick of True Accessories
(effects every 10th tick, as in game). Per set: both states warmed up, then 5 alternating blocks of 1,000 ticks;
median per block, median of the blocks. Mimic: 1,000 warm-up ticks, then the median of 1,000 ticks.

## Measurements
| Hot path | When it runs | Cost |
|----------|--------------|------|
| 9 slots with bonus pieces (crown, goggles, necklace, 2 rings, gloves, belt, shoes, elytra) | every tick per player | **+0.4 µs** |
| 9 slots with ability pieces (Cowboy Hat, Miner's Goggles, Panic Necklace, rings, Pickaxe Heater, Universal Attractor, Rooted Boots, elytra) | every tick per player | **+1.5 µs** |
| Putting a piece on or taking it off | once per change | **+10 µs** |
| Mimic, resting, player nearby | every tick per Mimic (every 20th tick without a player within 32 blocks) | **34 µs** |
| Mimic, awake | every tick per Mimic | **37 µs** |

The absolute tick times of the two sets differ (51 µs vs 34 µs empty) because the runner speeds up during the test;
only the difference inside one set (empty vs worn, measured alternately) is meaningful.

Not measured separately:
- Campsites: generated once per chunk while the world is created (Artifacts' placement, 1 in 10 of 40 tries).
- Auto-smelt (Pickaxe Heater) and experience bonus (Golden Hook): only when a block or mob drops loot.
- Loot pools: added once while loading data.

## Interpretation
- A tick has 50 ms. The ability set costs about 0.003 % of it per player; a Mimic costs about as much as a vanilla
  mob of similar AI (comparable to a player tick here), and resting Mimics far from players tick only every second.
- Both sets stay far below the budget of +0.5 ms per tick; the game test fails above it.

## Limitations
- Shared CI runners vary by about ×2; not measured on a real gaming PC (re-measure with the launcher builds).
- Client frame time of the worn models and the Mimic renderer is not measured (software rendering on CI).
