# True Essentials – status
_Owned by the True Essentials chat. Only that chat edits this file._

**Current (2026-12-10):** 0.1.0 in development. E1 (sort and transfer), E2 (Shift-drag, mouse wheel) and E3 (auto refill) checked by the owner;
E4 (star on new items) checked, star smaller and also in the worn backpack. E5 (shulker boxes) checked. E6 (stackable potions and stews) checked – package 1.0 done. B2 and B3 checked; B1 (frames) reworked and checked. B4 (armor stands) checked. B5 (bookshelves: every wood, glint, names) and G1–G3 (food values, golden armor bar, loot beams) built, wait for the owner's check (tested together). Next: B4 armor stands, B5 bookshelves, then 3.0 (G1 food values with overeat, G2 golden armor bar to 40, G3 loot beams), trash can, reminder of the tooltip rework at the end.

Shared mixin target: `AbstractContainerScreen` (key press, position, click) with the read-only accessors of True Accessories and
True Backpacks. Key R is also True Combat's sheath key: ours works only inside inventory screens, but the vanilla controls
screen marks both as a conflict. Other mixins: `LocalPlayer.handleEntityEvent`, `MultiPlayerGameMode.dropItem` (both only listen).

Measured in CI: sorting a full double chest on the server takes 0.36 ms (median of 50; the very first one 14 ms).

Open: icon (before 0.1.0 is finished).

## Requests to other chats
- **True Combat chat (2026-12-11):** with a weapon or the bare hand, a left click on a **non-living** entity (item frame,
  painting, armor stand, boat, minecart, …) starts a True Combat attack instead of vanilla's attack click, so frames are not
  hit and their item does not pop out (owner found it with item frames). `AttackClient.onAttackPressed` returns `true` when
  `minecraft.hitResult` is an `EntityHitResult` whose entity is not a `LivingEntity` (or is an armor stand); please let
  vanilla attack those (return `false`).
- **True Backpacks chat:** R in the backpack screen uses `BackpackMenu.SORT` (menu button id 1); please keep the id.

## History
- 2026-12-09: chat started, scope: quality-of-life features from several reference mods.
- 2026-12-10: feature list by the owner, spec, E1 approved as recommended and built.
- 2026-12-10: owner feedback on E1 (hotbar) done; E2 approved as recommended and built.
- 2026-12-10: E3 approved (refill after dropping on by default, backpack as a later step) and built.
- 2026-12-10: E1 to E3 checked by the owner. E4 approved (gold by default; white, cyan, red, color of the item name) and built.
- 2026-12-12: owner review points done one by one: loot beams (Vitral port, screen, shader layers), food values (AppleSkin port), armor/hearts above 20 (Classic/Compressed/Golden, amber outline), bookshelves (vanilla books, chiseled of every wood, glint only inside slots).
- 2026-12-11: owner review of 3.0 and B5 – eight points to rework; loot beams first: rebuilt from Loot Beams (Vitral) plus LootBeams 3.6.1/1.2.6, own settings screen. Next: food tooltip/HUD, armor outline, bookshelves (owner's list).
- 2026-12-11: owner – continue; B5 tested together with 3.0. G1–G3 built (health preview, F3 and loot beam nameplates/particles left out).
- 2026-12-11: B4 checked. B5 built (bookshelves of every wood, glint and names for chiseled bookshelves).
- 2026-12-11: B1 rework checked; True Combat works on the frame click. B4 built (arms, 13 Bedrock poses; no turning, no shears, no texture).
- 2026-12-11: owner check B2/B3 OK. B1 reworked: only Shift + right click with a glass pane hides a frame; lock (honeycomb/shears) and Shift + left click removed, everything else vanilla. True Combat issue with left clicks on frames requested from the True Combat chat.
- 2026-12-11: owner – B1 to B3 together (bigger steps); B1 as recommended (glass pane, empty frames show up, honeycomb lock). B2/B3 decided by development with the references (owner asked for bigger steps). Built.
- 2026-12-11: E5 and E6 checked by the owner. Renamed backpacks are sorted with R (request of True Backpacks: `isBackpack` before `isRealContainer`). Auto refill from the worn backpack built with True Backpacks' `refill_from_backpack` payload (setting `refillFromBackpack`, on).
- 2026-12-10: E4 checked; star 10 % smaller and also in the worn backpack (pick-up, magnet). E5 approved as recommended.
