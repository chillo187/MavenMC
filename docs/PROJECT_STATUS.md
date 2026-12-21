# Project Status

_Last updated: 2026-12-11_ (overview only – mod details are in `docs/status/`)

## Current phase
**Phase 0 – Project Foundation: complete.** All decisions recorded, local environment ready.
Launcher UI concept approved (design reference for Phase 4, see ROADMAP).

**Phase 1 – Mod Development Foundation: complete (2026-12-02)**, pending the owner's in-game check of the
networking example (done). Completion report: `docs/phases/PHASE_01.md`.

**Phase 2 – First Mod Collection: completed 2026-12-04** (report in `docs/phases/PHASE_02.md`). Mod development
continues as a permanent parallel track, one chat per mod. **The status of each mod lives in its own file
`docs/status/TRUE_<NAME>.md`** (rules: `docs/status/README.md`) so that parallel chats never edit the same lines.

| Mod | Version | State | Status file |
|-----|---------|-------|-------------|
| True Core | 0.4.0 | bundled in every mod; changes need a lock (see below). 0.4.0 (2026-12-11): True settings screen + Mod Menu entrypoint (ADR-0019) | – |
| True ModMenu | 0.3.0 | 0.3.0 done 2026-12-11 (owner check passed): works for every mod without Mod Menu, takes Mod Menu's place next to it (ADR-0020); CurseForge beta 0.3.0 prepared (owner uploads) | `docs/status/TRUE_MODMENU.md` |
| True Timber | 0.1.0 | released internally | `docs/status/TRUE_TIMBER.md` |
| True HUD | 0.2.0 | released internally 2026-12-12 (Inspector, Pick-up Notifier, server part) | `docs/status/TRUE_HUD.md` |
| True Combat | 0.9.0 | CurseForge beta prepared 2026-12-21, owner uploads (own chat) | `docs/status/TRUE_COMBAT.md` |
| True Weapons | 0.1.0 | 0.1.0 complete 2026-12-06 (W1–W5 checked by the owner); not released (own chat) | `docs/status/TRUE_WEAPONS.md` |
| True Backpacks | 0.6.0 | 0.6.0 finished 2026-12-11: modules rework M1–M5 (quiver, tool belt, magnet as bay modules, wheel, models; spec section 13); not released (own chat) | `docs/status/TRUE_BACKPACKS.md` |
| True Accessories | 0.3.1 ready (not published) | A1–A5 (0.1.0), special abilities S1–S4 and Mimic (0.2.0), 4 new pieces S5 (0.3.0) done (own chat) | `docs/status/TRUE_ACCESSORIES.md` |
| True HealthBar | 0.1.0 | 0.1.0 complete 2026-12-10 (HB1–HB6 checked by the owner); CurseForge beta page prepared 2026-12-19, owner uploads (own chat) | `docs/status/TRUE_HEALTHBAR.md` |
| True Perspective | 0.2.0 | 0.2.0 complete 2026-12-10 (five F5 views, semi-transparent character, elytra flight, mount steering, happy ghast flight), checked by the owner; CurseForge beta prepared 2026-12-10 (owner uploads) (own chat) | `docs/status/TRUE_PERSPECTIVE.md` |
| True Essentials | 0.1.0 (first version complete, not released) | 1.0 inventory, 2.0 building and 3.0 gameplay built and checked by the owner (2026-12-12); completion report in docs/status/TRUE_ESSENTIALS.md. Later: trash can, tooltip rework (owner), icon. |
| True Portals | 0.1.0 (in development) | TP1 (Smart Return, piglin switch) checked 2026-12-11; TP2 (fixed links), TP3a (free portal shapes), TP3b (lying portals), TP4a (datapack types) and TP4b (portal colours) built; TP8a Portal Stick + editor built; colour links, TP8b frequencies and TP8c name tags and TP8d portal designer and TP8e block list and TP8f Portal Control Block and TP8g blueprints, TP8h ignition, TP5a coordinates and TP6a hub built; blueprint control, portal looks (water/lava/end) and particles built; owner checks TP2 onwards later in one go; not released (own chat) | `docs/status/TRUE_PORTALS.md` |
| True Enchanting | 0.1.0 (in development) | spec approved 2026-12-12; E0 skeleton and E1 descriptions done, E0–E5 done (descriptions, table, level slider, grindstone, Enchanter Fix), E6+E7 all 22 enchantments built (owner check pending); not released (own chat) | `docs/status/TRUE_ENCHANTING.md` |
| True Monsters | 0.1.0 (in development) | started 2026-12-12; M1 Magma Monitor, M2 Ash Guardian, Flame Ghost, Magma Beetle and M3 Mud Blaze, Lantern Slime, M4 Forest Stag, Root Biter, Blossom Moth and M5 Forest Spider, Ghost Stump, M6 Dryad, Carnivorous Plant (checked by the owner), M7 Frill Lizard (tameable, rideable; working name), M8 bosses Elder Ent and Naga Queen built, owner check pending; not released (own chat) | `docs/status/TRUE_MONSTERS.md` |

**Parallel-chat locks** (one owner at a time; set and clear the entry in the same push as the work):

| Shared area | Locked by | Since |
|-------------|-----------|-------|
| True Core (`minecraft/core`) | – | – |

**Phase 4 – MavenMC Launcher: started 2026-12-03** (owner approval). 4.1 plan + ADR-0013 (Tauri 2) written;
owner decisions 2026-12-03: Windows first, scope 4.2–4.8, no code signing for now. 2026-12-04: Microsoft login
(4.7) deferred – the owner does not want to give private data for an Azure account; 4.3–4.6 continue without it. 4.2 launcher skeleton done (workflow "Launcher" builds the Windows installer; versions pinned via
the "Launcher bootstrap" workflow because this environment cannot download packages) – owner check OK 2026-12-04.
4.3 catalog in the launcher done (verification in Rust core, offline copy, Mods tab) – owner check OK 2026-12-04.
4.4 instances done (create/rename/delete, mod selection with dependencies, verified install) – owner check pending.
4.5 game installation done (Minecraft, Java, Fabric from the official sources, verified; Downloads view) – owner
waived the visual check; real installation runs in CI on Linux and Windows.
4.6 game start done (developer test mode, log view, stop, crash detection; CI starts the real game) – owner check pending.
Fix 2026-12-04: the catalog public key had never been committed (root .gitignore `*.pem`); now committed and
the Publish catalog workflow fails if it is missing (match confirmed). Plan: `docs/phases/PHASE_04.md`.

**Phase 3 – Distribution Backend: complete (owner approval 2026-12-03)** (owner approval). Local only, no Docker
yet (owner decision 2026-12-02, ADR-0012 amendment); organised for a later move to Docker on the owner's server.
3.1–3.4 done (signed catalog, publish bundle, local file server, CI end-to-end);
3.5 release flow done (workflow "Publish catalog", guide `docs/guides/PUBLISHING_THE_CATALOG.md`); owner set
the secret `CATALOG_SIGNING_KEY` 2026-12-03, first real bundle built, public key in
`backend/distribution/release/catalog-signing.public.pem`.
3.6 done 2026-12-03 (move-preparation guide, security review with fixes, completion report in PHASE_03.md) –
approved by the owner 2026-12-03. Plan: `docs/phases/PHASE_03.md`. Note: GitHub push triggers were unreliable for ~1 h on
2026-12-02; builds can be started manually (workflow_dispatch). Plan: `docs/phases/PHASE_02.md`.
- 1.1 Git repository, Gradle wrapper 9.8.2, empty multi-project – **done** (`gradlew help` green,
  private repo https://github.com/chillo187/MavenMC, `main` pushed).
- 1.2 `testmod` skeleton – **done**: `build` green; `runClient` logs common + client init;
  `runServer` logs common + dedicated-server init and no client init (convention plugin moved to 1.4).
- 1.3 item + block registration with DataGen – **done** (verified in-game: creative tabs, textures, names,
  block drops itself; recipes deferred).
- 1.4 `true_core` + convention plugin `mavenmc.fabric-mod` + ADR-0006 – **done** (build green; testmod jar
  contains `META-INF/jars/true_core-0.1.0+mc26.3.jar`; dedicated server loads core + testmod, no client code).
- 1.5 configuration system (ADR-0007) – **done** (8 unit tests green; welcome message verified in-game).
- 1.8 CI moved forward: GitHub Actions builds and tests every push (`.github/workflows/build.yml`).
- 1.7 dedicated server check – server game tests (`src/gametest`) run with every `build`, locally and in CI.
  The owner accepted the Minecraft EULA for this automated test server (2026-12-02).
- 1.6 networking example – **done** (CI green; verified in-game by owner).
- 1.9 performance baseline – **done** (`docs/benchmarks/2026-12-02-baseline.md`).
- 1.10 guides – **done** (`docs/guides/`).
- Known: one Gradle 10 deprecation remains and comes from Fabric Loom 1.19.7 itself ("Reading injected
  service of type Project at execution time"); our own deprecated settings syntax was fixed. Re-check on Loom updates.

Workflow (since 2026-12-02): Claude pushes branches to GitHub, CI builds and tests them, green work is
merged into `main`; the owner pulls `main` and does visual in-game tests (see CLAUDE.md).

## Decisions
| Topic | State |
|-------|-------|
| Fabric as loader (ADR-0002) | Decided |
| ADRs for decisions (ADR-0001) | Decided |
| Minecraft 26.3 + Java 25 (ADR-0003) | Decided |
| Monorepo layout (ADR-0004) | Decided |
| Version policy: older MC versions stay playable, port without time pressure | Decided (owner) |
| Gradle Kotlin DSL (ADR-0008) | Decided |
| Config system: own minimal JSON + Codec config in `true_core` (ADR-0007) | Decided |
| `core` distribution: own mod, bundled jar-in-jar (ADR-0006) | Decided |
| Mod ID prefix `true_` (ADR-0005) | Decided |
| Java package root `net.mavenmc` (ADR-0005) | Decided |
| License: proprietary (ADR-0005); True Combat GPL-3.0-or-later (ADR-0015) | Decided |
| Hosting: GitHub repo `chillo187/MavenMC` (ADR-0005) | Decided – public with a fresh history since 2026-12-05 (owner decision; old history in a private archive) |
| Mod Menu API compatibility via reflection (ADR-0010) | Decided |
| Tauri vs. alternatives for launcher | Deferred (Phase 4) |

## Local development environment (checked 2026-12-02)
Tool versions verified by the owner via PowerShell on 2026-12-02.

| Item | Status |
|------|--------|
| OS | Windows (x64), device "shinobi" |
| Project folder `D:\MavenMC` | Exists, was empty before Phase 0 |
| Git repository | ✅ Initialised, branch `main`, remote `origin` = private GitHub repo |
| Java | ✅ Eclipse Temurin JDK 25.0.5.1 (`javac 25.0.5.1`), user-level `JAVA_HOME` = `C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot`. Oracle Java 8 runtime remains on PATH (not used by the build) |
| Git | ✅ Git for Windows 2.56.1 |
| IntelliJ IDEA ≥ 2025.3 | ✅ Installed by owner (unified IntelliJ IDEA, free tier) |
| Gradle | Not needed globally (wrapper will be used) |
| Node.js / Rust | Not needed before Phase 3/4 |

Verification commands (PowerShell):
```powershell
java -version        # expect 25.x
javac -version       # expect 25.x (JDK, not only JRE)
git --version
echo $env:JAVA_HOME
```

## Phase 0 deliverables
README.md, CLAUDE.md, .gitignore, docs/PROJECT_VISION.md, docs/ARCHITECTURE.md,
docs/TECH_STACK.md, docs/ROADMAP.md, docs/DEVELOPMENT_STANDARDS.md,
docs/PERFORMANCE_STANDARDS.md, docs/SECURITY.md, docs/COMPATIBILITY_POLICY.md,
docs/TESTING_STRATEGY.md, docs/PROJECT_STATUS.md, docs/decisions/ (README, 0000–0004),
docs/phases/PHASE_01.md.

## Known risks
- Frequent Minecraft game drops with breaking changes → recurring porting effort.
- Third-party libs (spark etc.) may lag behind new versions.
- Launcher MS-auth requires an Azure app registration and Mojang/Microsoft approval for
  Minecraft API access – long lead time, start early (before Phase 4).
- Monetization must follow Minecraft Usage Guidelines (server cosmetics only).
- Scope is very large (MMORPG) → strict phase discipline.
