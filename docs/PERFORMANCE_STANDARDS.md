# Performance Standards

**Rule: no performance claim without a reproducible measurement.**

## Budgets (initial, refined after the Phase 1 baseline)
| Metric | Budget per mod (vs. baseline) |
|--------|-------------------------------|
| Server tick time (MSPT), idle world | ≤ +0.5 ms |
| Server tick time, stress scenario | defined per mod |
| Client frame time, typical scene | ≤ +5 % |
| Startup time (client to title screen) | ≤ +500 ms |
| Heap after world load | ≤ +50 MB |
| Allocation rate in hot paths (per tick) | no per-tick allocations in steady state where avoidable |

Budgets are targets, not guarantees; any exceedance must be documented and approved.

## Measuring
- **Baseline:** vanilla + Fabric Loader + Fabric API on the pinned Minecraft version.
- **Tools:** Java Flight Recorder (JFR) for CPU/allocations; spark (once verified compatible)
  for in-game tick profiling; `/tick` commands and server MSPT logs.
- **Environment recorded:** CPU, RAM, OS, JVM version and flags, world seed, view/simulation distance.
- **Repetition:** ≥ 3 runs, report median and spread.
- Results stored under `docs/benchmarks/<date>-<topic>.md`.

## Coding rules
- Never do world/disk/network I/O on the server or render thread.
- Cache lookups in hot paths; avoid streams/lambdas allocating per tick in hot loops.
- Scheduled work spread over ticks; heavy computations async with results applied on the main thread.
- Networking: send deltas, batch packets, never per-tick full syncs.
- Render: reuse buffers, respect the current rendering abstraction (26.x is moving towards a
  backend-independent renderer; avoid raw OpenGL calls).

## Automation (Phase 1+)
- Headless dedicated-server benchmark script (fixed seed, fixed duration, records MSPT).
- CI runs it on demand / nightly, not per PR (noisy shared runners).
