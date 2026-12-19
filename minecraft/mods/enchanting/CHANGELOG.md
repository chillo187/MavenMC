# Changelog – True Enchanting

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions: SemVer + `+mc<minecraft>`.

## [Unreleased]
### Added
- E0: mod skeleton (loads on client and server, listed in True ModMenu), client game test.
- E1: a description under every enchantment in tooltips – all 43 vanilla enchantments and the three True Combat
  enchantments, English and German, short and without numbers (dark grey); books always, equipment while
  Shift is held (settings); a grey Shift hint; description keys `.desc` / `.description` / `.info` of other
  mods are shown too.
- E2a: reroll button in the enchanting table (takes the book's place while an item lies in it; 1 lapis and
  5 experience points, settings; free in creative); the offer hint shows the description of the hinted
  enchantment.
- E2b: item and lapis stay in the enchanting table after closing and circle above the book; all players at the
  table share them; breaking the table drops them (setting). The reroll button is 25 % smaller.
- Fix: lapis used up by rerolling no longer keeps floating above the table.
- E4: disenchanting at the grindstone – enchanted item + plain book gives an enchanted book with all enchantments
  (the item stays, curses stay on it); a book with several enchantments + plain book splits off one; 1 level per
  moved enchantment, shown like the anvil cost (settings).
- The grindstone cost is shown shorter ("Cost: 2") right under the result, clear of the input slots.
- E3: a slim level slider under the enchanting table offers sets the level of the third offer (3 up to what the
  bookshelves allow, max. 30); the enchantments stay random (setting).
- The level slider is smaller and sits centred in the free strip above the offers (owner review).
- E5: Enchanter Fix – carpets, torches, lanterns, fences and other non-full blocks between the enchanting table
  and its bookshelves no longer block them; full blocks still do (setting).
- The level slider now sets how many bookshelves count (0 up to all): all three offers change exactly as vanilla
  with that many shelves, costs stay 1/2/3 levels and lapis; it starts at the right end, so an untouched table is
  plain vanilla (owner review).
- E6: nine new enchantments for weapons and ranged – Illager's Bane, Frostbite, Executioner, Ambush, Beheading,
  Frostshot, Quickdraw, Longshot, Steady Aim – obtainable like vanilla, with short descriptions (EN/DE).
- E7: thirteen more enchantments – Replenish, Auto Smelt, Vein Miner, Steadfast, Cushioning, Featherstep, Silk Step,
  Last Stand, Smartstop, Glider, Counterguard, Curse of Fragility, Curse of Irreparability (curses only from loot).
- E10: a small item icon and a theme colour in front of every enchantment name (vanilla and True Enchanting), both
  switchable in the settings.
