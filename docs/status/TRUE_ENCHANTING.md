# True Enchanting – status
_Owned by the True Enchanting chat. Only that chat edits this file._

**Current:** 0.1.0 in development. Spec approved 2026-12-12 (`docs/specs/TRUE_ENCHANTING.md`). E0 (mod
skeleton) in `main`; E1 descriptions reworked after the owner review (short, no values, no max level); E2a (reroll button,
descriptions on table hints) checked by the owner; E2b (items stay in the table) checked by the owner; E4 (grindstone disenchanting) checked by the owner; E3 (level slider) checked by the owner; E5 (Enchanter Fix) built, owner check pending; level slider reworked 2026-12-13 (shelf count) checked by the owner; E6 and E7 (all 22 enchantments) built, owner checks them together later. E8 (book look) dropped by the owner 2026-12-18. E10 (icons and colours) built 2026-12-19. Next: E9 visible effects. Not released.

## Requests to other chats
- (none)

## Notes for other chats
- True Combat: our descriptions for `true_combat:acrobat`, `longfooted` and `stamina` live in our lang files;
  True Combat needs no change.
- True Accessories: `auto_smelt` (E7) smelts block drops with the game's smelting recipes in the Fabric loot drop event; drops the Pickaxe Heater already smelted have no recipe and stay, so both never double. No change needed in True Accessories.

## History
- 2026-12-12: chat started; 13 reference mods analysed (owner doc "True Enchanting – Analyse der Referenzmods und
  Konzept"); owner decisions recorded in spec section 9; E0 skeleton (module, shared-file lines, client game test)
  merged.
- 2026-12-12: E1 descriptions (mixin on `ItemEnchantments.addToTooltip`, texts for 43 vanilla + 3 True Combat
  enchantments from the real 26.3 enchantment data).
- 2026-12-12: owner review of E1: texts short and without values, dark grey, "(max. V)" removed. E2a: reroll button
  (replaces the book while an item lies in the table), hint descriptions, server game tests switched on.
- 2026-12-12: owner checked E2a (button 25 % smaller requested). E2b: items stay in the table (shared slots kept by the
  block entity, synced to clients, floating render extending the vanilla table renderer, dropped on removal).
- 2026-12-12: owner checked E2b; fixed: lapis used up by rerolling kept floating. E4 grindstone disenchanting built
  (after Grind Enchantments). E3 postponed until the owner picks the level-choice UI (question asked in chat).
- 2026-12-12: owner checked E4 (shorter cost label done). E3: slim level slider for the third offer, built in game
  after the owner rejected drawn mockups ("must see it in game").
- 2026-12-12: owner checked E3 (slider smaller, above the offers). E5 Enchanter Fix built (rule: non-full blocks transmit).
- 2026-12-13: owner review of the slider: it now sets how many bookshelves count (0 to all), all three offers follow
  vanilla's calculation, it starts at the right end (plain vanilla). Enchanting without lapis only happens in creative (vanilla).
- 2026-12-13: owner checked the slider rework. E6 built: nine enchantments as data files plus small Java parts
  (freeze effect, three conditions, Beheading via the Fabric loot drop event, Quickdraw mixins for bow power,
  pull animation and zoom). Next: E7 (enchantments 10–22).
- 2026-12-13: E7 built on the owner's request ("alle weiteren Verzauberungen", checked together later): 13
  enchantments; Java parts: block break event (Replenish, Vein Miner), loot drop event (Auto Smelt), damage event
  (Last Stand, Counterguard), client tick (Smartstop, Glider), mixins for Featherstep (game events), Silk Step
  (farmland, big dripleaf) and the Curse of Irreparability (anvil, grindstone).
- 2026-12-18: E8 dropped by the owner after seeing drawn books and numbers as pictures: books stay vanilla.
- 2026-12-19: owner saw icons and colours in in-game screenshots and approved both; E10 built with two client settings.
