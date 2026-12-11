# True Essentials – status
_Owned by the True Essentials chat. Only that chat edits this file._

**Current (2026-12-10):** 0.1.0 in development. E1 (sort and transfer), E2 (Shift-drag, mouse wheel) and E3 (auto refill) checked by the owner;
E4 (star on new items) checked, star smaller and also in the worn backpack. E5 (shulker boxes) checked. E6 (stackable potions and stews) built, waits for the owner's check. Next: package 1.0 is complete; then the inventory trash can and 2.0 (building), spec `docs/specs/TRUE_ESSENTIALS.md`.

Shared mixin target: `AbstractContainerScreen` (key press, position, click) with the read-only accessors of True Accessories and
True Backpacks. Key R is also True Combat's sheath key: ours works only inside inventory screens, but the vanilla controls
screen marks both as a conflict. Other mixins: `LocalPlayer.handleEntityEvent`, `MultiPlayerGameMode.dropItem` (both only listen).

Measured in CI: sorting a full double chest on the server takes 0.36 ms (median of 50; the very first one 14 ms).

Open: icon (before 0.1.0 is finished).

## Requests to other chats
- **True Backpacks chat:** R in the backpack screen uses `BackpackMenu.SORT` (menu button id 1); please keep the id.
- **True Backpacks chat:** auto refill shall also use the worn backpack when the inventory has nothing (owner 2026-12-10). Needed:
  a small request the client can send, "put one stack of this item from the worn backpack into this hand slot", checked by the
  server. Please say how we can call it without a code dependency (e.g. a payload id and its fields).

## History
- 2026-12-09: chat started, scope: quality-of-life features from several reference mods.
- 2026-12-10: feature list by the owner, spec, E1 approved as recommended and built.
- 2026-12-10: owner feedback on E1 (hotbar) done; E2 approved as recommended and built.
- 2026-12-10: E3 approved (refill after dropping on by default, backpack as a later step) and built.
- 2026-12-10: E1 to E3 checked by the owner. E4 approved (gold by default; white, cyan, red, color of the item name) and built.
- 2026-12-10: E4 checked; star 10 % smaller and also in the worn backpack (pick-up, magnet). E5 approved as recommended.
