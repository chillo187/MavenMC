# ADR-0003: Minecraft target version

- **Status:** Accepted (owner approved 2026-12-02; toolchain versions delegated to development)
- **Date:** 2026-12-02

## Final decision
| Component | Version |
|-----------|---------|
| Minecraft | **26.3** |
| Java | **25 (LTS)** – JDK: Eclipse Temurin 25 (via Gradle toolchain) |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.168.0+26.3 |
| Fabric Loom | 1.19.7, plugin id `net.fabricmc.fabric-loom` |
| Gradle | 9.8.2 via wrapper |
| Names | Mojang official names |

Pinned in `minecraft/gradle.properties` on 2026-12-02. Loom/Gradle deviate from the Fabric 26.3 blog post
(Loom 1.17, Gradle 9.6.0) because Fabric's official example mod for 26.3 now uses Loom 1.19 and
Gradle 9.8.2; we pin the latest stable Loom 1.19 release instead of the example's SNAPSHOT.
Moving to 26.4 or later happens via a new ADR when the catalog is ported.

## Context (as of 2026-12-02)
- Minecraft switched to year-based versions with several game drops per year
  (26.1 March, 26.2 June, 26.3 September 2026). 26.4 ("Winter Drop") is in pre-release
  (26.4-pre-3, Fabric API 0.168.1+26.4 published 2026-12-01).
- Since **26.1**, Minecraft is **unobfuscated** and requires **Java 25**. Fabric no longer
  continues Yarn mappings; mods use Mojang names and the `net.fabricmc.fabric-loom` plugin.
- Mods built for 1.21.11 or older do not run on 26.x without porting.
- Fabric for 26.3: Loom 1.17, Gradle 9.6.0 recommended; latest stable Loader 0.20.1;
  Fabric API 0.168.0+26.3 (2026-12-01).
- 26.3 brought significant API changes (fuel/compost via item components, data-driven brewing,
  block transformers, reloadable recipe/advancement registries, worldgen restructuring,
  GLFW → SDL input, ongoing rendering rework).

## Options
| Option | Pros | Cons |
|--------|------|------|
| 1.21.11 (last obfuscated) | Large existing mod ecosystem, Java 21 | Dead end: Yarn not continued, every later port has the big unobfuscation jump; we have no legacy code that needs it |
| 26.1.2 | First unobfuscated, more settled | Already two drops behind; 26.2/26.3 API changes would hit us immediately |
| **26.3** | Current stable, Fabric API actively maintained, newest APIs (fewer upcoming breaking changes for new code), Java 25 LTS | Ecosystem (spark, other libs) still catching up; next drop 26.4 imminent |
| 26.4 | Newest content | Not released yet; Fabric API still pre-release builds |

## Recommendation
Develop on **Minecraft 26.3 + Java 25 (LTS)** with Fabric Loader 0.20.1, Fabric API 0.168.0+26.3,
Loom 1.17.x, Gradle 9.6.x (exact patch versions pinned at Phase 1 start).

Re-check at Phase 1 kickoff: if 26.4 has been released **and** Fabric API has a non-pre-release
build for it, prefer 26.4 instead – we have no code yet, so switching before Phase 1 is free.

Rationale: we write all mods from scratch. An older version saves nothing and guarantees a
large migration later. Following current drops (see COMPATIBILITY_POLICY) keeps each port
small. Java 25 is an LTS release, so the toolchain stays stable across several drops.

## Consequences
- Plan for one catalog-wide port per game drop (estimate effort after the first port).
- Verify spark and any other library for 26.3 before relying on it.
- IntelliJ IDEA ≥ 2025.3 required.
