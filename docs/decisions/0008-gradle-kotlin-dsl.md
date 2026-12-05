# ADR-0008: Gradle Kotlin DSL for build scripts

- **Status:** Accepted (development decision, delegated by owner)
- **Date:** 2026-12-02

## Context
Gradle build scripts can be written in Groovy (`build.gradle`) or Kotlin (`build.gradle.kts`).
Fabric's example mod uses Groovy; Fabric's template generator also offers Kotlin build scripts.

## Options
1. Groovy DSL – matches most Fabric documentation snippets 1:1; dynamic, errors show up late.
2. **Kotlin DSL** – statically typed, IDE auto-completion and error highlighting, Gradle's
   recommended default for new builds, natural fit for shared convention plugins in `build-logic/`.

## Decision
Kotlin DSL for all build scripts (`settings.gradle.kts`, `build.gradle.kts`, convention plugins).

## Consequences
- Fabric/Loom Groovy snippets must be translated (straightforward; Loom supports Kotlin DSL).
- Typos in build scripts fail at configuration time instead of silently misbehaving.
