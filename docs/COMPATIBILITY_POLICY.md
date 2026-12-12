# Compatibility Policy

## Supported Minecraft versions (owner decision 2026-12-02)
- Exactly **one** active development target at a time (the "primary target"): **26.3** (ADR-0003).
- Minecraft ships several "game drops" per year (26.1, 26.2, 26.3, 26.4 …), each with
  breaking changes for mods. There is no LTS line.
- **No porting pressure:** players keep using the older Minecraft version until we have ported.
  The catalog/launcher shows for every mod version which Minecraft version it supports, and
  players choose the Minecraft version per instance (CurseForge-style).
- Released builds for older Minecraft versions stay downloadable; they are never deleted.
- Porting to a new drop starts only after Fabric API has a stable build for it. The whole catalog
  is ported together, then the primary target moves (new ADR). New features are developed only
  for the primary target; older targets get critical fixes only if explicitly decided.
- Multiplayer servers always run a pinned, tested combination and may lag behind the newest drop.
- **Exception (owner 2026-12-12): True ModMenu for 26.4.** True ModMenu 0.3.0 (with True Core 0.4.0 and the Mod Menu API
  copy) is offered once as a download for Minecraft 26.4. It lives only on the branch `port/26.4-modmenu` (26.4 versions,
  GUI API changes ported, only these projects built, same tests and release check). `main` and all other mods stay on
  26.3. Later True ModMenu changes are ported to 26.4 only on the owner's request; the branch ends when the whole
  catalog moves to 26.4.

## Version pinning
Single source of truth (`minecraft/gradle.properties` / version catalog):
`minecraft_version`, `loader_version`, `fabric_api_version`, `loom_version`, Java toolchain.

## `fabric.mod.json` dependencies
- `depends`: `minecraft` (narrow range, e.g. `~26.3`), `fabricloader` (`>=` tested version),
  `fabric-api`, `java` (`>=25`), and `true_core` if used.
- `recommends`/`suggests` for optional integrations between our mods.
- `breaks` for known incompatible versions.

## Between our mods
- Every mod works alone (with `core` if needed).
- Combination matrix of official packs is tested before release.
- Public APIs of `core` follow SemVer; breaking changes only in MAJOR versions.

## Saves, configs, network protocol
- World data uses versioned codecs with migrations; never silently drop data.
- Config files carry a `schemaVersion` and are migrated on load.
- Network payloads are versioned per mod; client/server mismatch produces a clear disconnect
  message, never a crash.

## Third-party mods
- We do not ship third-party mods. Popular performance mods (e.g. Sodium, Lithium) are tested
  on a best-effort basis; incompatibilities are documented.
- Since 2026-12-10 (owner decision) the combined development run (`:mods:modmenu:runClient`) always loads Sodium and
  Iris with a shader pack, and the release check starts finished jars with them (versions in `gradle.properties`).
