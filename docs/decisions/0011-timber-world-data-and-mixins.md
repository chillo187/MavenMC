# ADR-0011: True Timber – placed-log tracking and its Mixins

- **Status:** Accepted
- **Date:** 2026-12-02
- **Deciders:** Development (Claude)

## Context
True Timber must never fell logs placed by players (spec T4) and shows a falling animation that unmodified
clients can see (spec T8). It is the first MavenMC mod that stores data in the world and the first that
needs Mixins.

## Options
1. Placed logs: (a) heuristic only (natural leaves required) – houses next to trees could be felled;
   (b) remember placed log positions per chunk.
2. Detecting placements: (a) Fabric API event – none exists for "block placed by player"; (b) Mixin.
3. Animation: (a) client mod with own renderer – players would need the mod; (b) vanilla block display
   entities driven by the server – their setters are private.

## Decision
- Placed logs are stored per chunk as a persistent Fabric **Data Attachment** (`true_timber:placed_logs`,
  a set of packed positions); entries are removed when the log breaks. Natural-leaf heuristic stays as a
  second safety net.
- One injection Mixin `BlockItemMixin` (RETURN of `BlockItem.placeBlock`, read-only) records placements.
- Two invoker Mixins (`DisplayAccessor`, `BlockDisplayAccessor`) call the private vanilla setters of
  display entities. Animation entities carry the tag `true_timber_falling`; leftovers loaded from disk
  (after a crash) are removed, and running animations finish when the server stops.
- The per-player on/off switch is a persistent player attachment (`true_timber:disabled`).

## Consequences
- World data: removing True Timber leaves only unused attachment data in chunks (ignored by vanilla).
- Mixins target stable vanilla methods; they are covered by the server game tests (placement recording).
- Display entities cost network traffic during a fall; bounded by 8 simultaneous falls and 600 blocks per
  tree (larger trees break instantly).
