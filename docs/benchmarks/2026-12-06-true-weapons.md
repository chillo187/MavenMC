# True Weapons performance check – 2026-12-06 (W5)

Targets: `docs/PERFORMANCE_STANDARDS.md` (no per-tick work in steady state, server tick ≤ +0.5 ms idle).

## Measurements
| What | Result | Samples |
|------|--------|---------|
| Hit-marker check per damage event on the server (runs for every damage) | **0.064 µs** (0.000064 ms) | 100 000 |
| Damage event on a husk, arrow from a player (vanilla arrow damage + hit-marker check, no client connected) | median 0.063 ms | 501 |
| Damage event on a husk, generic damage (reference) | median 0.003 ms | 501 |

Source: CI run [47663431502](https://github.com/chillo187/MavenMC/actions/runs/47663431502) (GitHub-hosted
`ubuntu-latest`), server game test `hitMarkerBenchmark`, log line `[benchmark] True Weapons hit marker`. The test
fails above 0.5 ms per damage event (guard for shared CI runners).

## Interpretation
- The hit-marker decision is two type checks; its cost is negligible. The difference between arrow and generic
  damage is vanilla's own arrow handling (attacker tracking, knockback) plus the first-run warm-up of the arrow
  path, not True Weapons.
- Per hit one small packet (1 byte payload) goes to the shooter; nothing is sent per tick.

## By design (not timed)
- No per-tick server work: items and bows only act when used; tier values are constants.
- Client: the hit marker is drawn only while it is shown (0.5 s); the bow/crossbow mixins replace vanilla's item
  checks with one extra type check and run only where vanilla already checks the held item.
- Models are static resources (no runtime model generation).

## Limitations
- Packet send to a real client not timed (the mock player has no network connection).
- Frame time with 3D bow models not measured; GPU cost of a few extra quads per held item is expected to be
  negligible. Re-measure with the launcher builds in Phase 6.
