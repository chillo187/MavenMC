# True Essentials – status
_Owned by the True Essentials chat. Only that chat edits this file._

**Current (2026-12-10):** 0.1.0 in development. E1 (sort and transfer) built, owner tried it and asked for one change (taking
items out no longer fills the hotbar) – done. E2 (Shift-drag, mouse wheel) built. Both wait for the owner's check.
Next: proposal for E3 (auto refill), spec `docs/specs/TRUE_ESSENTIALS.md`.

Shared mixin target: `AbstractContainerScreen` (key press, position, click) with the read-only accessors of True Accessories and
True Backpacks. Key R is also True Combat's sheath key: ours works only inside inventory screens, but the vanilla controls
screen marks both as a conflict.

Measured in CI: sorting a full double chest on the server takes 0.36 ms (median of 50; the very first one 14 ms).

Open: icon (before 0.1.0 is finished).

## Requests to other chats
- **True Backpacks chat:** R in the backpack screen uses `BackpackMenu.SORT` (menu button id 1); please keep the id.

## History
- 2026-12-09: chat started, scope: quality-of-life features from several reference mods.
- 2026-12-10: feature list by the owner, spec, E1 approved as recommended and built.
- 2026-12-10: owner feedback on E1 (hotbar) done; E2 approved as recommended and built.
