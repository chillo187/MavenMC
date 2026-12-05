# Testing Strategy

## Test levels (mods)
| Level | Tool | What | When |
|-------|------|------|------|
| Unit | JUnit 5 | Pure logic (config parsing, codecs, math, validation) without game bootstrap | every build |
| Game tests | Fabric GameTest API (`src/gametest`, `@GameTest` + `GameTestHelper`) | In-world behaviour: block placement, item use, server logic | every `build`, locally and in CI (headless dedicated server) |
| Client tests | Fabric client game test API (`src/gametest`, `runClientGameTest`, headless via `xvfb-run` in CI) | Screens, rendering smoke tests, client networking; True ModMenu since 2026-12-02 | every push (CI job "Client game tests") |
| Dedicated server smoke test | covered by the server game tests | Server starts with all mods, no client entrypoint runs | every `build` |
| Data generation check | Fabric DataGen | Generated resources are up to date (diff check) | every PR |
| Performance | `minecraft/scripts/benchmark-server.sh` via the manual `Benchmark` workflow | Startup, tick time, heap: baseline vs. change | on demand |
| Manual | Checklist per release | Gameplay, multiplayer with 2 clients | per release |

## Rules
- Critical systems (networking, config, persistence, later auth and payments) require automated tests.
- A bug fix comes with a regression test where technically possible.
- Tests must be deterministic (fixed seeds, no wall-clock dependence).
- CI: GitHub Actions, Java 25 (Temurin), Gradle cache; `./gradlew build` + game tests + server smoke test.

## Later phases
- Backend: unit + integration tests (Testcontainers/PostgreSQL), API contract tests.
- Launcher: Rust unit tests, UI component tests, end-to-end install test in a temp instance.
- Community packs: schema validation fuzzing.
