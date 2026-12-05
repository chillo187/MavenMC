# ADR-0005: Mod ID prefix, package root, license and repository hosting

- **Status:** Accepted (owner decision 2026-12-02) – naming parts (1, 2) superseded by ADR-0009;
  license and hosting (3, 4) still valid
- **Date:** 2026-12-02

## Context
Before any code exists we need stable identifiers and a decision on code visibility and hosting.

## Decisions
1. **Mod ID prefix `msmc_`** – e.g. `msmc_core`, `msmc_testmod`, `msmc_combat`.
   Changing it is free until the first public release. Afterwards mod IDs are permanent:
   worlds, configs and recipes reference items/blocks by `<modid>:<name>`; renaming would
   make those items disappear from existing worlds (only fixable with migration code).
2. **Java package root `net.modshopmc`** – derived from `modshopmc.net`. The domain is not
   registered yet; the package name works without owning it, but registering the domain
   before public release is recommended to avoid confusion.
3. **License: proprietary, all rights reserved; source code private.**
   Note: published mod JARs contain compiled Java bytecode, which can be decompiled. Private
   source protects the repository, history, build setup and unreleased work – not shipped code.
   Logic that must stay secret (multiplayer server systems, anti-cheat, shop) therefore runs
   only on our servers and is never shipped in client mods. No code obfuscation of mods
   (hurts debugging and compatibility, little real protection).
   Third-party licenses (Fabric API: Apache-2.0, Fabric Loader: Apache-2.0) are respected.
4. **Hosting: private GitHub repository under the owner's account `chillo187`.**
   Purpose: off-site backup, full version history, later CI (GitHub Actions) and collaboration.
   The repo can be transferred to a GitHub organisation later without losing history.

## Consequences
- Repository is created at Phase 1 start (owner logs in; no credentials are ever stored in the repo).
- Redistribution terms for published mod files are written before the first public release.
