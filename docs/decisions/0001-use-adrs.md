# ADR-0001: Use Architecture Decision Records

- **Status:** Accepted
- **Date:** 2026-12-02

## Context
ModShopMC is a long-running project developed with AI assistance across many sessions.
Decisions must stay traceable so they are not silently reverted or re-discussed.

## Decision
Record every larger technical decision as a numbered Markdown ADR in `docs/decisions/`
(lightweight Nygard format, template `0000-template.md`).

## Consequences
- Slight overhead per decision; much better traceability.
- AI sessions read the ADR index before changing architecture.
