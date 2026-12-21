# CLAUDE.md – MavenMC working rules

Compact, permanent rules. Detailed specs live in `docs/`. At the start of every session read
`docs/PROJECT_STATUS.md` (current phase, open decisions) and `docs/decisions/README.md`.
**Keep this file up to date:** whenever a decision changes the essentials below, update this file
in the same change (short – details belong in `docs/`).

## Project essentials (current)
- Free Minecraft mod ecosystem on Minecraft: Java Edition + **Fabric**. No own loader/engine/fork.
- Target: **Minecraft 26.3, Java 25 (Temurin), Fabric Loader 0.20.x, Fabric API +26.3,
  Loom 1.19.x (`net.fabricmc.fabric-loom`), Gradle 9.8.x wrapper, Kotlin DSL, Mojang names**
  (ADR-0003, ADR-0008). Versions only in `minecraft/gradle.properties`.
- **Monorepo** (ADR-0004): `minecraft/` (Gradle/Fabric), later `backend/`, `launcher/`, `web/`,
  `servers/` – a folder is created only when its phase starts.
- Version policy: one active development target; older Minecraft versions stay playable and their
  mod builds stay downloadable; porting to new drops without time pressure (COMPATIBILITY_POLICY).
- Naming (ADR-0009): project/launcher **MavenMC**; mods are called **"True <Name>"** (e.g. True Combat,
  True Core) with mod IDs `true_<name>` (permanent after first release). Java packages are
  `net.mavenmc.<module>` – never `true` in a package name (`true` is a Java keyword).
- Source code is hosted in the **public** GitHub repo `chillo187/MavenMC` (public with a fresh history since
  2026-12-05, owner decision); mod releases/downloads stay unpublished until all mods and the launcher are done. **True Combat is GPL-3.0-or-later** (ADR-0015, to port Epic Fight code); Epic Fight *assets* are
  "All rights reserved" and may only be used with the Epic Fight team's written permission.
  Never publish releases, push to other remotes or change repo visibility without owner approval.
  Exception (owner 2026-12-10): the owner uploads True Perspective and True ModMenu (2026-12-19 also True HealthBar
  and True HUD, 2026-12-21 True Combat)
  himself to CurseForge as **beta**;
  texts and logos in `docs/curseforge/`, jars only from the workflow "Release check". CurseForge texts always follow
  `docs/curseforge/TEMPLATE.md` (owner rule 2026-12-11).
- Work **only** in the repository `chillo187/MavenMC`. The owner's GitHub account can reach other, unrelated
  repositories: **never** read, clone, push to or otherwise touch any repository other than MavenMC.
  Public open-source references (e.g. Mod Menu, MIT) may be read via the web per `docs/phases/PHASE_02.md`.
- **The repository is public:** never commit personal data (names, e-mail or postal addresses, phone numbers),
  credentials, private correspondence or the Epic Fight permission itself (kept privately by the owner).
- Phases 0–9 in `docs/ROADMAP.md`. Current phase: see PROJECT_STATUS (Phase 4 – Launcher started 2026-12-03, ADR-0013; mods continue in parallel).

## Working with the owner
- Talk to the owner in **German**, in plain language. The owner is an IT professional but not a
  software developer: explain technical terms briefly, always give a clear recommendation.
- **Technical decisions** (libraries, build setup, code structure, toolchain versions) are made by
  development and documented as ADRs – the owner only needs to approve phase results.
- **Owner decisions:** scope, phases, product features, licensing, naming/branding, accounts,
  costs, legal topics, monetization.
- Plans stay small: one topic after another.
- Every message to the owner contains all commands and steps needed now, complete and copy-ready.
  Never refer to instructions from an earlier message ("as described before").
- Feature proposals (owner rule 2026-12-08): only propose and build what Epic Fight (base) and its extension mods or
  other known mods actually provide – check it in their files first, invent nothing. An own idea is allowed only when
  labelled exactly "EIGENER VORSCHLAG".
- Test commands for the owner always start **all** True mods (`.\gradlew.bat :mods:modmenu:runClient`) for
  compatibility, not only the mod under test – unless a test strictly needs one mod alone (owner rule 2026-12-06).
- Code, identifiers, file names, commit messages and technical docs in **English**.

## Workflow (since 2026-12-02)
- Claude works in its own clone of `chillo187/MavenMC` and pushes feature branches
  (`feature/*`, `fix/*`, `docs/*`, `ci/*`). GitHub Actions (`.github/workflows/build.yml`) builds and
  tests every push. Only a green branch is fast-forwarded into `main`; `main` must always be green.
- Claude reads CI results itself and fixes failures before involving the owner.
- **Efficient workflow (owner rule 2026-12-11, details `docs/guides/CI_AND_MERGE_WORKFLOW.md`):** save time and
  credits only through better workflow, never through less quality, analysis, tests or completeness. No own
  sleep/polling loops or repeated status queries: after a push run `tools/ci/wait.sh <commit>` (event-driven,
  exact commit) in the background and keep working. Pending is never "green"; merge only with
  `tools/ci/merge-to-main.sh`. **Final handover = green, merged into `main`, pullable, with the visual-test checklist.**
  Check locally what can be (workflow YAML, scripts, JSON, Node tests), batch a package into one push, keep tool
  output small, fix failure causes instead of re-running.
- The owner only pulls `main` (`git pull` in `D:\MavenMC`) and does visual in-game tests.
  Do not write files directly into the owner's folder anymore (it would conflict with `git pull`).

## Scope discipline
- Phases run **one after another**; a phase starts only with explicit owner approval. **Mod development is a
  permanent parallel track** (owner decision 2026-12-02): each True mod is developed in its own chat
  (spec → packages → release); this main chat covers the roadmap phases and cross-mod topics (core, CI, docs).
- **Parallel chats** (rules in `docs/status/README.md`): each mod belongs to one chat, which edits only its own
  folder, spec and status file `docs/status/TRUE_<NAME>.md`; changes to another mod are requested, not made;
  True Core only with the lock in `docs/PROJECT_STATUS.md`; rebase on the newest `main` before every push to it;
  check in-game conflicts with the combined True ModMenu run.
- No changes outside the agreed task scope without a stated reason.
- No destructive operations (deleting files/branches, force-push, rewriting history,
  dropping data) without explicit approval.
- Never install global software or change system settings unasked – document missing
  prerequisites instead.

## Technical ground rules
- Quality, performance and modularity have top priority.
- Check every Minecraft/Fabric API against the **current official docs**
  (docs.fabricmc.net, fabricmc.net/develop). Never invent or use outdated APIs.
- Versions are pinned in one place (`minecraft/gradle.properties` / version catalog) – never elsewhere.
- Strict client/server separation (split source sets). Gameplay logic is server-authoritative;
  the server validates every client packet.
- Module direction: `mods/* → core` only. No circular dependencies. Mod-to-mod only as
  optional integration. `core` holds only what ≥ 2 mods need today – no speculative systems.
- Prefer Fabric API over Mixins; every Mixin needs a justification comment.
- No unnecessary dependencies; every new dependency needs a reason (PR / ADR).
- No secrets, tokens or credentials in the repository.
- No performance claims without measurements (`docs/PERFORMANCE_STANDARDS.md`).
- No hidden workarounds: fix the cause or document a known issue.

## Documentation duties
- **Whenever the plan changes** (owner decision, new/changed phase or package), update in the same session:
  `docs/ROADMAP.md`, the affected `docs/phases/PHASE_XX.md`, `docs/PROJECT_STATUS.md` and the owner's roadmap
  whiteboard (claude.ai artifact "MavenMC – Ökosystem & Fahrplan"). Tell the owner in one line that it was updated.
  Mod chats update only their own mod: its ROADMAP line and its whiteboard card (owner decision 2026-12-10).
- Larger technical decisions → new ADR in `docs/decisions/` (template `0000-template.md`).
- Update your status at the end of every work session: mod chats their `docs/status/TRUE_<NAME>.md` (and their
  row in the PROJECT_STATUS mod table), the main chat `docs/PROJECT_STATUS.md`.
- Each phase ends with a completion report in `docs/phases/PHASE_XX.md`.

## Quality gates (from Phase 1 on)
- `./gradlew build` passes (compile, unit tests, checks); game tests green.
- Critical systems (networking, config, persistence, auth) have automated tests.
- Dedicated server starts without loading client classes.

## Legal
- Minecraft EULA and Usage Guidelines: mods and modpacks stay free, no pay-to-win,
  no paid downloads, no redistribution of Minecraft files; monetization only via cosmetics
  on our own servers.
