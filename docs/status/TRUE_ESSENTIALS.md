# True Essentials – status
_Owned by the True Essentials chat. Only that chat edits this file._

**Current (2026-12-12):** first version (0.1.0) complete and checked by the owner – see the completion report below.
Not released yet. CurseForge beta page prepared on owner request (2026-12-19): `docs/curseforge/TRUE_ESSENTIALS.md`. Later: inventory trash can, tooltip rework (owner's own project).

Shared mixin target: `AbstractContainerScreen` (key press, position, click) with the read-only accessors of True Accessories and
True Backpacks. Key R is also True Combat's sheath key: ours works only inside inventory screens, but the vanilla controls
screen marks both as a conflict. Other mixins: `LocalPlayer.handleEntityEvent`, `MultiPlayerGameMode.dropItem` (both only listen).

Measured in CI: sorting a full double chest on the server takes 0.36 ms (median of 50; the very first one 14 ms).

Icon: `tools/essentials/make_icon.py` (128 px mod icon, 400 px CurseForge logo).

## Completion report – first version 0.1.0 (2026-12-12)
**Scope:** three packages, every feature approved before building and checked in-game by the owner.

| Package | Features | References |
|---|---|---|
| 1.0 Inventory | E1 sort and transfer (key R, buttons), E2 Shift-drag and mouse wheel, E3 auto refill (incl. worn backpack), E4 star on new items, E5 shulker boxes like bundles (preview, wheel, ender chest), E6 potions/stews stack to 16 | ClientSort, Mouse Tweaks, Stack Refill, Item Highlighter, Easy Shulker Boxes |
| 2.0 Building | B1 invisible frames (glass pane), B2 free ladders, upright chains, extend downwards, B3 fences/walls/panes connect, B4 armor stands with arms and 13 Bedrock poses, B5 (chiseled) bookshelves of every wood, shelf contents synced, names, glint | Invisible Frames, Climbable Chains, Better Walls, Armor Stand Poses, Handy Bookshelf, Variant Bookshelves |
| 3.0 Gameplay | G1 food values (AppleSkin port), G2 armor up to 40, armor/hearts above 20 Classic/Compressed/Golden (amber), G3 loot beams (Vitral port) with settings screen and shader support | AppleSkin, Loot Beams (Vitral), LootBeams (EnsoX) |

**Works where:** singleplayer and own servers with everything; on foreign servers the client parts (sorting by clicks, mouse,
refill, star, shulker preview, tooltips, HUD, loot beams) – server rules (stack sizes, ladders, connections, armor 40,
frames, poses, bookshelves, food sync) only with the mod on the server. Server rules are synced to the client and reset to
vanilla on servers without the mod.

**Quality:** 59 settings in True ModMenu (plus the loot beam screen), 25 mixins (14 common, 11 client), each with a
justification; 15 server game tests, 10 client game test scenes with screenshots, unit tests for config and sorting; CI
green on every merge. Measured: sorting a full double chest on the server 0.36 ms (median of 50).

**Lessons from the owner review (2026-12-11/12):** where a reference mod exists, its code is ported and then optimised
(loot beams, food values, shelf glint) instead of drawn anew; shader support means vanilla render types that packs already
know, no own effects.

**Known / later:** inventory trash can (owner: later); durability tooltip and tooltip overhaul are the owner's separate
tooltip rework; icon 128 px before the release; release only with owner approval.

## Requests to other chats
- **True Combat chat (2026-12-11):** with a weapon or the bare hand, a left click on a **non-living** entity (item frame,
  painting, armor stand, boat, minecart, …) starts a True Combat attack instead of vanilla's attack click, so frames are not
  hit and their item does not pop out (owner found it with item frames). `AttackClient.onAttackPressed` returns `true` when
  `minecraft.hitResult` is an `EntityHitResult` whose entity is not a `LivingEntity` (or is an armor stand); please let
  vanilla attack those (return `false`).
- **True Backpacks chat:** R in the backpack screen uses `BackpackMenu.SORT` (menu button id 1); please keep the id.

## History
- 2026-12-19: icon and CurseForge beta page (owner: prepare for CurseForge); release check run.
- 2026-12-12: armor stand menu also opens from the plate edge outside the stand's hit box (owner: did not open with boots).
- 2026-12-12: armor stand inventory (owner request): base plate right click, 4 armor + 2 hand slots, live preview, pose button; game test and screenshot green.
- 2026-12-12: bookshelf glint (Handy Bookshelf port, book mask) checked, with and without shaders. Owner: trash can stays for later; completion report for the first version written.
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
