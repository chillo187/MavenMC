# Phase 4 – MavenMC Launcher

- **Status:** **Paused 2026-12-10 (owner decision)** after 4.6. Done: 4.1–4.6 (4.4 and 4.6 still wait for the owner's
  check); open: 4.8; 4.7 deferred. Resumes only with the owner's go.
  Started 2026-12-03 (owner: "Phase 4 kann beginnen"; this also approves the Phase 3 report).
  Owner decisions taken 2026-12-03 (all four as recommended).
- **Goal:** a desktop app that signs in with the official Microsoft account, installs Minecraft 26.3 + Fabric
  + selected True mods into isolated instances (verified against the signed catalog) and starts the original
  game. Design reference: approved launcher UI concept (ROADMAP, interim step).

## Approach
- **Technology (ADR-0013):** Tauri 2 (Rust core) + React + TypeScript in `launcher/`. Built and tested in CI;
  the owner gets a Windows installer as a download – no development tools needed on his PC.
- **Catalog:** the launcher reads the signed catalog from Phase 3 (base URL `http://127.0.0.1:8080` locally,
  the own domain later), verifies signature, expiry, sequence and every SHA-512. Public key built in.
- **Microsoft login:** official Microsoft identity platform → Xbox Live → XSTS → Minecraft services,
  ownership check. Needs our own Azure app registration **and Mojang's approval** (manual review via
  https://aka.ms/mce-reviewappid; without it Minecraft services answer 403). Tokens only in the OS credential
  store. Until approval, the game can be started only in a developer-only test mode that is not part of
  release builds.
- **Game files** come directly from Mojang (version manifest, libraries, assets, Java runtime) and Fabric
  (Fabric Meta) – nothing of Minecraft is redistributed by us.

## Packages
| # | Package | Status |
|---|---------|--------|
| 4.1 | Plan, ADR-0013, owner decisions | ✅ |
| 4.2 | Launcher skeleton: `launcher/` (Tauri 2 + React/TS), dark UI shell after the design concept, settings, CI build with Windows installer artifact | ✅ owner check 2026-12-04 (visual polish follows in 4.3) |
| 4.3 | Catalog in the launcher: download + verify (signature, expiry, sequence, hashes), Mods tab with list and details; visual polish (fonts, search, status bar) | ✅ owner check 2026-12-04 |
| 4.4 | Instances: create/rename/delete isolated instances, choose True mods, dependency/conflict resolution, install + update with hash checks | ✅ CI – owner check pending |
| 4.5 | Game installation: Minecraft 26.3 (Mojang manifest, libraries, assets), Java runtime, Fabric Loader + Fabric API | ✅ CI (real installation on Linux and Windows runners) – owner check optional |
| 4.6 | Start game + log view + crash detection (developer test mode until Mojang approval) | ✅ CI (game start test under xvfb) – owner check pending |
| 4.7 | Microsoft login + ownership check, token storage in the OS credential store, refresh, logout (needs approval) | **deferred** (owner decision 2026-12-04, see below) |
| 4.8 | Internal launcher release, security review, docs, completion report | open |

Later (not Phase 4 unless the owner decides otherwise): modpacks tab and community packs (Phase 5),
servers tab (Phase 6), instance backups, launcher self-update, macOS/Linux installers, code signing.

## Owner decisions (decided 2026-12-03)
1. **Microsoft/Mojang access:** owner creates the free Azure app registration "MavenMC Launcher" with his
   Microsoft account and submits the Mojang request. Recommendation: start now – the review time is unknown. **Yes.**
2. **Platforms:** Windows first (owner's PC); macOS/Linux installers later. Recommendation: Windows first. **Yes.**
3. **Scope:** packages 4.2–4.8 as listed; modpacks, servers, backups, self-update later. Recommendation: yes. **Yes.**
4. **Code signing:** no certificate for internal builds (Windows shows "unknown publisher" / SmartScreen);
   decide before a public release (costs). Recommendation: no certificate now. **Yes.**

## Instances (4.4) – notes
- Stored in the launcher's data folder (`%APPDATA%\net.mavenmc.launcher\instances\<id>`), each with its own
  `minecraft/` game folder; nothing outside `instances/` is written or deleted.
- Dependency resolution: chosen mods + required True mods; Minecraft, Java, Fabric Loader and Fabric API are
  provided by the game installation (4.5); True Core is bundled in every mod (jar-in-jar).
- Companion mods (2026-12-05, ADR-0016): third-party libraries a True mod requires or recommends but must not
  bundle (Bendable Cuboids for True Combat) are pinned in `launcher/core/src/companions.rs` (version, Modrinth URL,
  size, SHA-512) and installed with the mod, downloaded from Modrinth and verified; they show up as dependencies.
  Update the pin together with `bendable_cuboids_version`. Libraries inside a mod jar (jar-in-jar) are left out of
  the catalog's dependencies (`backend/distribution/src/modmeta.ts`).
- Known simplification: dependency version ranges are not evaluated yet – the newest non-withdrawn version for
  the instance's Minecraft version is used. Revisit when mods have several supported versions at the same time.

## Game installation (4.5) – notes
- Versions come from `minecraft/gradle.properties` (same as the mods): Minecraft, Fabric Loader, Fabric API, Java.
- Sources: Mojang version manifest/JSON, libraries, assets, logging config and Java runtime (SHA-1 from Mojang's
  metadata); Fabric loader profile (meta.fabricmc.net) and libraries/Fabric API (maven.fabricmc.net, SHA-1 published
  with each file). HTTPS only; every file is verified before it is used; existing files are re-checked and repaired.
- Shared folder `game/` in the launcher data folder; `profiles/<mc>-fabric-<loader>.json` holds what 4.6 needs.
- If Fabric publishes a newer library version than Mojang (e.g. ASM), Fabric's replaces Mojang's on the classpath.
- Not yet: macOS runtime layout (Windows first), LZMA-compressed runtime downloads (raw files are used).

## Game start (4.6) – notes
- Command line from the launch profile: Mojang + Fabric argument lists (rules evaluated, `${placeholders}` filled),
  instance game folder, shared assets/libraries, memory from the settings (default 4096 MB).
- Fabric API is copied (verified) into the instance's mods folder before every start.
- Developer test mode (`offline-test-mode` cargo feature of the Tauri app): offline start with a local player
  name from the settings, singleplayer only. Enabled in the internal CI installer; **a public release build must
  not enable it** (checked in 4.8).
- Log view in the launcher window (last 1000 lines), stop button, crash detection (exit code ≠ 0 or a new crash report).

## Microsoft login deferred (owner decision 2026-12-04)
An app registration needs an own Microsoft Entra tenant; a personal Microsoft account only gets one by creating an
Azure account, which asks for full personal data (name, address, phone, credit card). The owner does not want to
provide private data. Login (4.7) and the Mojang request are deferred; 4.3–4.6 continue without it (game start
only in the developer test mode). Options for later (owner decision): registration by a business entity or
another responsible person, or another way to get a tenant. The acceptance criterion "sign in with Microsoft"
moves with 4.7.

## Acceptance criteria
- A fresh Windows PC: install launcher, sign in with Microsoft (after approval), create an instance with True
  mods, game starts with Fabric and the selected mods.
- Every downloaded file is hash-verified; a manipulated catalog or file is refused (tests).
- Tokens never in plain files or logs; no secrets in the repository.
- Instances are isolated; deleting one never touches others or the official Minecraft launcher folder.
- Measured: launcher start time and memory use (`docs/PERFORMANCE_STANDARDS.md`).
