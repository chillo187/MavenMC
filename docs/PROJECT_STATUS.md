# Project Status

_Last updated: 2026-12-05_

## Current phase
**Phase 0 – Project Foundation: complete.** All decisions recorded, local environment ready.
Launcher UI concept approved (design reference for Phase 4, see ROADMAP).

**Phase 1 – Mod Development Foundation: complete (2026-12-02)**, pending the owner's in-game check of the
networking example (done). Completion report: `docs/phases/PHASE_01.md`.

**Phase 2 – First Mod Collection: completed 2026-12-04** (report in `docs/phases/PHASE_02.md`; True Dodge in
progress in its own chat). Started 2026-12-02 with True ModMenu. Spec `docs/specs/TRUE_MODMENU.md`
approved 2026-12-02; 2.1–2.6 done and checked in game; 2.7 done in CI (client game tests on every push,
performance check `docs/benchmarks/2026-12-02-true-modmenu.md`, release workflow). True ModMenu 0.1.0 is
released internally (pre-release, owner-checked). Second mod True Timber 0.1.0: complete and released internally (pre-release,
owner-checked). Mod development continues as a parallel track, one chat per mod. Third mod True HUD (working
title True InventoryHUD): **True HUD 0.1.0 released internally 2026-12-04** (with True ModMenu 0.1.1 and True Core 0.2.0). Core change: True Core 0.2.0 adds `Setting.Action` (settings button), used by True HUD and True ModMenu.
Fourth mod **True Combat** (own chat): spec `docs/specs/TRUE_COMBAT.md` approved 2026-12-04 – one mod for all
combat mechanics, each switchable; "True Dodge" merged into it; 0.1.0 = dodge roll (packages 2.18–2.22). 2.18 done and owner-checked; 2.19 (enchantments) done and owner-checked; 2.20–2.21 done and owner-checked; **True Combat 0.1.0 released internally 2026-12-04** (2.22; benchmark
`docs/benchmarks/2026-12-04-true-combat.md`). Next: **combat system plan approved 2026-12-04** (`docs/specs/TRUE_COMBAT_SYSTEM_PLAN.md`, phases C1–C6; block and parry folded into C4); C1 in progress. 2026-12-04: owner switched to an Epic Fight port – True Combat is GPL-3.0 (ADR-0015), Epic Fight
animation assets used with written permission (kept privately by the owner, not in the repository). Epic Fight combos checked by the
owner (OK); combat stances, standstill attacks, `/truecombat testkit` (dev only) and bending arms/legs (Bendable Cuboids,
ADR-0016) in main. 2026-12-05: repository is public with a fresh history (old history in the owner's private
archive); wrist (item bones), quaternion blends (SlerpFade), Epic Fight attack speeds, animation bench
(`AnimationBench`, workflow `bench.yml`) with exact frames matching the Epic Fight reference. Owner decisions 2026-12-05: axe = tool,
Epic Fight attack rhythm, no lock-on, no skills/books; next C2 → C3 (incl. dual weapons) → C4 (guard). Smooth
animations checked by the owner (spam jitter fixed). 2026-12-05: C2 (Epic Fight hit boxes from recorded swings,
ADR-0017; multi-target, durability per target, swing through grass, root motion) and C3 dash/air attacks + dual
wielding done; C4 guard + C5 stamina done (no parrying, rolls cost stamina, roll key left Alt), waiting for the
owner's check. R = sheathe/draw into a weapon slot on the body (owner 2026-12-05, replaces the combat/travel
mode) done, waiting for the owner's check. Fixes 2026-12-05 (bench-verified): left-hand items without the half-turn correction (it made them float; test models now define the left-hand display), off-hand sheath blade down, greatsword diagonal on the back, vanilla spears use the spear moveset (tag). Owner check OK 2026-12-05. Mace = sword combos + vanilla smash after a fall; hold = charged attack postponed (owner 2026-12-05). C2, C4, C5 owner check OK 2026-12-05. C6 done 2026-12-05: weapon trails (setting, owner decision), True Weapons guide, benchmarks (hit detection 0.012 ms median), launcher installs Bendable Cuboids (companion mods); True Combat 0.7.0 prepared (version, changelog), visual checks OK 2026-12-05. **No releases for now** (owner 2026-12-05): nothing is published until all mods and the launcher are done; then everything goes public together. Next: True Weapons in its own chat. **True Weapons spec approved 2026-12-05** (`docs/specs/TRUE_WEAPONS.md`, W1–W5); W1 in progress. Core change: **True Core 0.3.0**
adds `ManagedConfig.reload()` (backward compatible; used by `/truecombat reload`).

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
| License: proprietary, source private (ADR-0005) | Decided |
| Hosting: private GitHub repo under account `chillo187` (ADR-0005) | Decided – repo created at Phase 1 start |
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
