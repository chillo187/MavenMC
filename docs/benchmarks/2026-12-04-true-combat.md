# True Combat performance check – 2026-12-04

Package 2.22. Spec targets (`docs/specs/TRUE_COMBAT.md` section 4): switched-off features cost nothing; no
per-tick work for players who are not rolling and have full charges; cooldown display below 0.02 ms per frame
without allocations; one small packet per roll and per state change, never per tick.

## Measurements
| Setup | Median per frame | p95 | Frames |
|-------|------------------|-----|--------|
| Cooldown display "always", 2 bars (Multi-Dodge I) | **0.0042 ms** | 0.0056 ms | 207 |

Measured: time of the True Combat HUD element per frame (checks + draw calls), client game test on
GitHub-hosted `ubuntu-24.04`, xvfb with software rendering. Source: CI run
[47363395642](https://github.com/chillo187/MavenMC/actions/runs/47363395642), log line
`[benchmark] True Combat cooldown display per frame`. The test fails above 0.5 ms (guard for shared CI).

Functional measurements from the same run: roll distance 3.00 blocks (configured 3); two enchanted rolls with
Longfooted III 11.99 blocks (2 × 6 configured).

## By design (not timed)
- Server: only players with a missing charge are ticked (`DodgeServer.RECHARGING`); everyone else costs nothing
  per tick. A switched-off dodge roll refuses requests before any other work.
- Network: one request per roll (client → server), one state update per roll / returned charge / settings or
  armor change, one animation packet per roll to nearby players. Nothing is sent every tick; the client
  simulates the recharge for the display.
- Rendering: the display and the two animation mixins create no objects per frame (a reused quaternion,
  a primitive-keyed map lookup).

## Limitations
- GPU time is not included. Not measured on a real gaming PC; re-measure with launcher builds in Phase 6.
