# ADR-0007: Own minimal JSON + Codec config system in msmc_core

- **Status:** Accepted (development decision, delegated by owner)
- **Date:** 2026-12-02

## Context
Every mod needs settings with defaults and validation. Configs must survive mod updates (schema changes)
and gameplay-relevant values must be decided by the server.

## Options
1. Existing config library (e.g. a Cloth Config / YACL-style lib) – feature-rich, in-game screens; but an
   extra runtime dependency for every mod, availability for each new Minecraft drop not under our control.
2. **Own minimal implementation in `msmc_core`** using what Minecraft already ships: Gson for JSON and
   Mojang's DataFixerUpper `Codec` for typed fields, defaults and range validation.

## Decision
Option 2. A mod describes its config as a `ConfigSpec` (file name, schema version, codec, defaults,
migrations) and loads it with `ConfigLoader.loadFromConfigDir(spec)`.
Behaviour: missing file → created with defaults; missing fields → defaults added; invalid file → defaults
used, clear error logged, file never overwritten; older `schemaVersion` → migrated step by step.

## Consequences
- No extra dependency; works on every drop Minecraft ships Gson/DFU with.
- No in-game config screen yet (can be added later, e.g. via Mod Menu integration, as a separate decision).
- JSON has no comments; documentation of options belongs in each mod's README.
- Client sync of server-authoritative values is added with the networking package (1.6).
