# Tech Stack

Legend: **Decided** = fixed by owner · **Recommended** = proposal awaiting approval ·
**Deferred** = decided in a later phase.

Versions checked on 2026-12-02 against fabricmc.net and docs.fabricmc.net.

## Minecraft / mods

| Item | Choice | Status | Notes |
|------|--------|--------|-------|
| Game | Minecraft: Java Edition | Decided | Original game only |
| Loader | Fabric Loader | Decided | Latest stable: 0.20.1 |
| API | Fabric API | Decided | Latest for 26.3: 0.168.0+26.3 |
| Minecraft target | **26.3** | Decided | See ADR-0003 |
| Java | **25 (LTS)**, Eclipse Temurin JDK | Decided | Required by MC since 26.1 |
| Names | Mojang official names | Decided | 26.1+ is unobfuscated; Yarn is not continued |
| Build | Gradle 9.8.2 (wrapper) multi-project | Decided | Same as Fabric's official 26.3 example mod |
| Gradle plugin | Fabric Loom 1.19.7 (`net.fabricmc.fabric-loom`) | Decided | Non-remap plugin for unobfuscated versions |
| Build scripts | Kotlin DSL | Decided | ADR-0008 |
| IDE | IntelliJ IDEA ≥ 2025.3 | Recommended | Needed for Java 25 / mixin support |
| Config | own minimal Codec-based config in `core` **or** existing lib | Open | ADR-0007 (Phase 1) |
| Tests | JUnit 5 + Fabric GameTest | Recommended | see TESTING_STRATEGY |
| Profiling | Java Flight Recorder, spark | Recommended | spark compatibility with 26.3 to be verified in Phase 1 |

Exact patch versions (Loom 1.17.x, Gradle 9.6.x, Fabric API build) are pinned at the start of
Phase 1 from https://fabricmc.net/develop.

## Launcher (Phase 4) – Decided (ADR-0013)
Tauri 2 + Rust + React + TypeScript (reviewed against Electron and JavaFX). Code signing and auto-updater
are decided before a public release.

## Website (Phase 5) – Deferred
Next.js + TypeScript.

## Backend (Phase 3) – Deferred
NestJS, PostgreSQL, S3-compatible object storage, CDN.

## Infrastructure
Git, GitHub, GitHub Actions, Docker, Linux servers. Git + GitHub: Recommended now; the rest Deferred.

## Explicitly rejected
- Own mod loader / Minecraft fork – violates project vision.
- Yarn mappings – not continued for unobfuscated Minecraft versions.
- Legacy `fabric-loom` plugin id / `modImplementation` for new code – only for obfuscated versions.
