# ADR-0002: Fabric as mod loader

- **Status:** Accepted (owner requirement, Phase 0 brief)
- **Date:** 2026-12-02

## Context
We need an established mod loader for Minecraft: Java Edition. Building our own is out of scope.

## Options
1. **Fabric** – lightweight, fast updates to new Minecraft versions, modular Fabric API,
   strong performance-mod ecosystem, official docs at docs.fabricmc.net.
2. NeoForge – larger API surface, heavier, slower to adopt new versions.
3. Quilt – Fabric-compatible fork, smaller ecosystem.

## Decision
Fabric Loader + Fabric API + Fabric Loom.

## Consequences
- We follow Fabric's update cadence and porting guides.
- Multi-loader support (e.g. NeoForge) is not planned; could be revisited via a separate ADR.
