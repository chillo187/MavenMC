# Phase 1 – Mod Development Foundation

- **Status:** Complete (2026-12-02) – pending the owner's in-game check of the networking example.
- **Prerequisites:** Java 25 JDK, Git, IntelliJ IDEA ≥ 2025.3 installed (see PROJECT_STATUS).

## Goals
A reproducible Fabric development environment and a minimal, tested foundation from which
real mods (Phase 2) can be built – without implementing any gameplay systems yet.

## Scope
In scope:
1. Reproducible build (Gradle wrapper, pinned versions, Java toolchain)
2. Gradle multi-project structure in `minecraft/`
3. `core` – minimal shared library (only if it has real content: config + networking helpers)
4. `testmod` – standalone technical test mod
5. Registration examples: one item, one block (incl. block item, model, texture, lang, loot table via DataGen)
6. Clean client/server separation (split source sets)
7. Minimal networking example (C2S request → server validates → S2C response)
8. Configuration management
9. Build and test processes (JUnit, GameTest, CI)
10. Dedicated server test
11. First performance baseline
12. Documentation: how to create and release a new mod

Out of scope: real gameplay content, launcher, backend, publishing to any platform.

## Technical requirements
- Minecraft / Loader / Fabric API / Loom / Gradle versions per ADR-0003, pinned in one place.
- Plugin `net.fabricmc.fabric-loom` (non-remap), Mojang names, `implementation` (no `modImplementation`).
- Java toolchain 25; `options.release = 25`.
- `splitEnvironmentSourceSets()` in every mod project.
- Shared build logic as convention plugin in `build-logic/` (no copy-pasted build scripts).
- Gradle wrapper with `distributionSha256Sum`.

## Target structure
```
minecraft/
├── settings.gradle.kts         # includes build-logic, core, testmod
├── build.gradle.kts
├── gradle.properties           # versions, mod group
├── gradle/libs.versions.toml
├── gradle/wrapper/
├── build-logic/                # convention plugin: mavenmc.fabric-mod
├── core/
│   └── src/{main,client,test,gametest}/
└── testmod/
    └── src/{main,client,test,gametest}/
```

## Work packages (small, one after another)
| # | Package | Result | Acceptance |
|---|---------|--------|-----------|
| 1.1 | Git repo + wrapper + empty multi-project | `./gradlew help` works | Builds on clean checkout with only JDK 25 installed |
| 1.2 | `testmod` skeleton (own build script) | Mod loads in `runClient` and `runServer` | Log shows mod init on both sides; client entrypoint not called on the dedicated server |
| 1.3 | Item + block registration + DataGen | Item/block in creative tab, correct model/name/loot | `runDatagen` output committed; manual in-game check (automated game test moved to 1.8; recipes deferred until the 26.3 recipe-provider API is verified) |
| 1.4 | `core` decision + skeleton + convention plugin | ADR-0006 accepted; convention plugin `mavenmc.fabric-mod` in `build-logic/`; `true_core` bundled into `testmod` via jar-in-jar | No circular deps; `testmod` depends on `core`; both mods load in client and server; testmod jar contains `META-INF/jars/true_core-*.jar` |
| 1.5 | Config system | ADR-0007; typed JSON config in `true_core` with defaults, validation, `schemaVersion`, migrations; testmod uses it server-side | Unit tests: defaults, invalid values, migration; welcome message configurable in-game (client sync of config values follows with networking in 1.6) |
| 1.6 | Networking example | Typed payloads, server-side validation, S2C reply rendered on client | Game test or client test; invalid packet rejected |
| 1.7 | Dedicated server check | Fabric server game tests (`src/gametest`) run with `build` | Headless dedicated server starts with all mods; block placement and config tests pass |
| 1.8 | CI | GitHub Actions: build, unit tests, game tests, server smoke | Green on `main` |
| 1.9 | Performance baseline | Vanilla+Fabric vs. +testmod: MSPT, startup, heap (JFR) | Report in `docs/benchmarks/` |
| 1.10 | Docs | `docs/guides/CREATING_A_MOD.md`, `docs/guides/RELEASING_A_MOD.md` | Another dev can create a new mod from docs only |

## Decisions to make during Phase 1
- ADR-0006: ship `core` bundled (jar-in-jar) vs. separate download.
- ADR-0007: config system – own minimal Codec/JSON-based config in `core` vs. existing library
  (e.g. a config lib that is available for 26.3). Recommendation: own minimal implementation,
  because it avoids an extra runtime dependency for every mod; re-evaluate if UI config screens are needed.
- ADR-0008: Kotlin DSL – decided at Phase 1 start.
- (Mod ID prefix and Java package root: decided in ADR-0005.)

## Tests
- Unit: config parsing/validation/migration, payload codecs.
- GameTest: block placement, item use, networking server logic.
- Smoke: dedicated server start/stop.

## Documentation deliverables
- Guides (1.10), updated PROJECT_STATUS, ADRs 0006–0008, completion report at the end of this file.

## Risks
- Fabric API/Loom changes during 26.4 release → pin versions, don't chase snapshots.
- Library availability for 26.3 (spark, config libs) → verify before use.
- Windows-specific build issues (paths, line endings) → `.gitattributes`, CI on Linux + Windows.

## Completion report (2026-12-02)

### Result
A reproducible Fabric 26.3 / Java 25 development environment with a shared core library, a fully
working technical test mod, automated tests and CI. Real mods can now be created by following
`docs/guides/CREATING_A_MOD.md`.

| Package | Result | Verified by |
|---------|--------|-------------|
| 1.1 Repo, wrapper, multi-project | Private repo `chillo187/MavenMC`, Gradle 9.8.2 wrapper | `gradlew help`, CI |
| 1.2 Test mod skeleton | `true_testmod` with common/client/server entrypoints | Owner: runClient/runServer logs |
| 1.3 Item + block + DataGen | Test item and block, generated models/lang/loot | Owner in-game; game test places block |
| 1.4 Core + convention plugin | `true_core` (jar-in-jar, ADR-0006), `mavenmc.fabric-mod` plugin | Owner: jar contents, server logs |
| 1.5 Config system | `ConfigSpec`/`ConfigLoader`/`ConfigField` (ADR-0007) | 8 unit tests; owner in-game (welcome message) |
| 1.6 Networking example | Server info request/response, validation + rate limit | 7 unit tests (codecs, rate limiter); owner in-game check pending |
| 1.7 Dedicated server check | Server game tests run with every `build` | CI: "All 4 required tests passed" |
| 1.8 CI | `.github/workflows/build.yml`, branch workflow, `main` always green | Every push |
| 1.9 Performance baseline | `scripts/benchmark-server.sh`, manual `Benchmark` workflow | `docs/benchmarks/2026-12-02-baseline.md` |
| 1.10 Documentation | `docs/guides/CREATING_A_MOD.md`, `RELEASING_A_MOD.md` | – |

### Deviations from the plan
- Convention plugin moved from 1.2 to 1.4 (no shared build logic before a second project existed).
- Crafting recipes deferred: the 26.3 recipe-provider API changed and is not yet verified.
- Dedicated server check implemented as Fabric server game tests instead of a separate script.
- CI runs on Linux only; client game tests and a Windows CI job are not set up yet.
- CI was moved forward so that Claude can build and test without the owner's machine.

### Known issues / follow-ups
- One Gradle 10 deprecation comes from Fabric Loom 1.19.7 itself – re-check on Loom updates.
- `actions/upload-artifact@v4` runs on a deprecated Node.js 20 runtime – update the action when convenient.
- Benchmark artifacts cannot be downloaded from Claude's environment; results are read from the run log.
- Client-side performance (frame time) is not measured yet.

### Ready for Phase 2
Owner decisions needed: the first mods (ideas, categories, scope) – Phase 2 starts only after approval.
