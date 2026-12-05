# ADR-0006: msmc_core as its own mod, bundled via jar-in-jar

- **Status:** Accepted (development decision, delegated by owner)
- **Date:** 2026-12-02

## Context
Several mods will share a small amount of code (config, networking helpers). Mods must stay
individually installable, also without our launcher.

## Options
1. **Separate download only** – players must install `msmc_core` manually; error-prone outside the launcher.
2. **Copy code into every mod (shading)** – duplicated classes, conflicts when several mods are installed.
3. **Own mod `msmc_core`, bundled into each mod via Fabric jar-in-jar (Loom `include`)** – one file per
   mod for players; Fabric Loader loads `msmc_core` only once and picks the newest bundled version.

## Decision
Option 3. `msmc_core` is a Fabric mod with its own id and SemVer version. Every mod that uses it declares
`"msmc_core": ">=x.y.z"` in `depends` and bundles it with `include(project(":core"))`.

## Consequences
- Public API of `msmc_core` must follow SemVer strictly (newest bundled version wins at runtime).
- `msmc_core` stays minimal: only code that at least two mods need today.
- The launcher may also install `msmc_core` explicitly later; Fabric Loader de-duplicates.
