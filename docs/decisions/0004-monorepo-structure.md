# ADR-0004: Monorepo with phase-based top-level folders

- **Status:** Accepted (owner approved 2026-12-02)
- **Date:** 2026-12-02

## Context
The ecosystem will contain Java (mods), Rust/TypeScript (launcher), TypeScript (backend, web)
and server configuration. Shared docs and cross-cutting changes (e.g. manifest format used by
backend and launcher) are expected.

## Options
1. **Monorepo** – one history, shared docs/ADRs, atomic cross-component changes; needs
   path-filtered CI.
2. Multi-repo – independent release cycles and permissions; docs and contracts drift apart,
   more coordination overhead for a small team.

## Decision (proposed)
Monorepo. Each component lives in its own top-level folder (`minecraft/`, `backend/`,
`launcher/`, `web/`, `servers/`) with its own build tool. Folders are created only when the
corresponding phase starts. CI workflows use path filters.

## Consequences
- Splitting later is possible (`git filter-repo`) if needs change.
- Public release of mod sources vs. private backend code may require a split – revisit in Phase 3
  (license/visibility decision).
