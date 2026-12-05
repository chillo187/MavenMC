# True Combat performance check – 2026-12-05 (combat system C1–C6)

Targets: `docs/specs/TRUE_COMBAT_SYSTEM_PLAN.md` section 5 – attack engine and collision below 0.05 ms per attacking
player per server tick, idle players cost nothing; `docs/PERFORMANCE_STANDARDS.md`.

## Measurements
| What | Median | p95 | Samples |
|------|--------|-----|---------|
| Hit detection: one tick of a sword swing swept against 4 husks (server) | **0.0121 ms** | 0.0583 ms | 2000 |
| Weapon trail: preparing the trail of one player per frame while it is shown (client) | **0.0521 ms** | – | trail frames of one attack |
| Cooldown/stamina display per frame (client) | **0.0031 ms** | 0.0042 ms | 443 |

Source: CI run [47538010063](https://github.com/chillo187/MavenMC/actions/runs/47538010063) (GitHub-hosted
`ubuntu-24.04`, client tests under xvfb with software rendering), log lines `[benchmark] True Combat …`. The tests
fail above 0.5 ms (guard for shared CI runners).

Result: hit detection is below the 0.05 ms target (median). The weapon trail is client-only and only runs during the
short trail window of an attack (about 0.1–0.3 s); its median includes the first frames after class loading.

## By design (not timed)
- Server: only players with a running attack are ticked by the attack engine; everyone else costs nothing.
- Network: one packet per attack click (client → server) and one animation packet per attack to nearby players;
  nothing per tick.
- Trails: computed from the recorded swing data (no extra network traffic), drawn only in third person.

## Limitations
- GPU time is not included; not measured on a real gaming PC (re-measure with launcher builds in Phase 6).
- The trail sample is small (one attack); repeat with more attacks if trails become heavier.
