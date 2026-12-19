# True Enchanting – specification

_Status: approved by the owner 2026-12-12 (answers in section 9); E0–E5 done, E6 and E7 built (all 22 enchantments)._
_Owned by the True Enchanting chat (see `docs/status/README.md`)._
_Owner-facing analysis (German): claude.ai doc "True Enchanting – Analyse der Referenzmods und Konzept"._

## 1. Goal
Improve the whole enchanting experience while staying vanilla-friendly: readable enchantment descriptions, a
friendlier enchanting table (the gamble stays), disenchanting onto books at the grindstone, decorations that no
longer block bookshelves, a small set of new vanilla-style enchantments and visible enchantment effects.
Mod id `true_enchanting`, Java package `net.mavenmc.enchanting`, folder `minecraft/mods/enchanting`.

## 2. References (licences handled by the owner, 2026-12-12)
| Reference | What we use |
|-----------|-------------|
| Enchantments Reforged (Fabric 26.3) | most of the new enchantments (bounded effects with cooldowns) |
| Enhanced Enchanting (NeoForge 1.21.1) | Illager's Bane, Curse of Irreparability, the "Enchanter" idea of choosing the enchanting level |
| Enchanted! (NeoForge 1.21.1) | further enchantments; description style with exact numbers per level |
| Tons Of Enchants (Forge 1.20.1) | nothing taken (duplicates of vanilla or far too strong) |
| Enchantment Descriptions (Darkhax, Fabric 26.3) | tooltip hook, description keys `.desc` / `.description` / `.info`, "books always / gear on Shift" |
| Enchantment Descriptions Compat, Enhanced Enchanting descriptions (resource packs) | nothing (own texts) |
| Enchant Icons (resource pack) | 14 category icons and colours – used in E10 (owner 2026-12-19) |
| Beautiful Enchanted Books (NeoForge 26.1.2) | per-book look – not used (E8 dropped 2026-12-18) |
| Enchantment Glows (resource pack) | optional glow of enchanted items (E9) |
| Grind Enchantments (Fabric 26.3) | grindstone: item + book → book; multi-book + book → move one enchantment |
| Dis-Enchanting Table (Fabric 26.3) | idea only; no extra block (owner) |
| Enchanter Fix (data pack) | decorations do not block bookshelves – as a rule instead of a 1,176-block list |
| Easy Magic (found, public page) | reroll button; items stay in the table and float above it |

Invent nothing beyond the references; own ideas only labelled "EIGENER VORSCHLAG" (owner rule 2026-12-08).

## 3. Features
### 3.1 Descriptions (E1)
- A description line under every enchantment in item tooltips: all 43 vanilla enchantments of 26.3, our own,
  and the three True Combat enchantments (texts shipped in our lang files – True Combat is not changed).
- **Short and plain, no values or formulas** (owner 2026-12-12): e.g. Fire Protection "Reduces fire damage.
  Burning lasts shorter.", Flame "Arrows burn and set the target on fire.". Dark grey text, indented.
- No maximum level after the name (owner 2026-12-12: removed).
- Books: always. Equipment: while Shift is held. Both settings (client).
- Other mods' enchantments: keys `enchantment.<ns>.<id>.desc`, `.description`, `.info` (same as Enchantment
  Descriptions), so existing description packs keep working. Missing description: no line, logged once.
- English and German.
- No icons and no extra colours in E1 (owner 2026-12-12: icons and colours are decided after everything else).
- E10 (owner 2026-12-19, after in-game screenshots): a small item icon in front of each enchantment name and a theme
  colour, as in Enchant Icons (vanilla icons and colours 1:1 from it, ours in the same scheme; curses dark red with a
  skull). Glyphs in the default font at U+E7A0… (outside Enchant Icons' range). Two client settings, both on:
  `nameIcons`, `nameColors`. Enchantments of other mods stay unstyled.
- Also shown in the enchanting table hint (E2).

### 3.2 Enchanting table (E2, E3)
- **The gamble stays** (owner 2026-12-12): never a free choice of a wanted enchantment. The table keeps the
  vanilla hint (one enchantment + "…?").
- **Reroll button** (Easy Magic): while an item with offers lies in the table, a vanilla-style button with a reroll
  icon takes the place of the book (16 × 16, owner 2026-12-12: 25 % smaller); a click gives new random offers for 1 lapis and 5 experience points (points, not
  levels; server settings; free in creative); the tooltip shows the cost; server-validated. Built in E2a.
- **Items stay** (Easy Magic, owner: yes): item and lapis stay in the table after closing and slowly circle above the
  book; everyone at the table shares the same two slots (no duplication); dropped when the table is removed. Server
  setting, default on. Built in E2b.
- **Descriptions** on the hint (3.1), client setting. Built in E2a.
- **Choose the enchanting level** (E3; owner decision 2026-12-13 replaces variant a): the slider sets how many of
  the bookshelves around the table count, from 0 up to all (vanilla counts at most 15). All three offers are computed
  exactly as vanilla would with that many shelves (like covering shelves with torches); costs (1/2/3 levels and
  lapis), random enchantments and hints stay vanilla. The slider starts at the right end (all shelves = plain
  vanilla) and is hidden without bookshelves. UI (owner 2026-12-12): a small slim slider without text, centred in
  the free strip above the offers (inset track, green filled part, small button-style knob; drag, click or mouse
  wheel); the window size stays. Note: the Enchanter of Enhanced Enchanting is a separate block where a level is
  typed in; the slider inside the vanilla table is our adaptation. Built in E3, reworked 2026-12-13.

### 3.3 Grindstone disenchanting (E4, Grind Enchantments)
- Enchanted item + plain book → enchanted book with all non-curse enchantments at full level; the item stays,
  without those enchantments. No item is lost.
- Book with several enchantments + plain book → one enchantment moves to the new book.
- Curses stay on the item (vanilla rule).
- Cost: 1 experience level per moved enchantment (server setting 0–10, owner: as recommended).
- Without a book the grindstone behaves exactly like vanilla.
- The cost shows under the result like the anvil's (green / red); the result cannot be taken (or shift-clicked)
  without enough levels; free in creative. Built in E4.

### 3.4 Enchanter Fix (E5)
- Blocks between table and bookshelf that are not full blocks (carpet, torch, lantern, fence, sign, furniture
  of other mods …) no longer block enchanting power (owner: only non-full blocks). Full blocks still block, as
  in vanilla. Rule-based, so new and modded blocks work without a list. Server setting, default on.

### 3.5 New enchantments (E6, E7)
22 enchantments (owner 2026-12-12: core selection as recommended), data-driven 26.3 enchantments as data files
(`data/true_enchanting/enchantment`, like True Combat), vanilla effect components wherever possible, small Java
hooks only where 26.3 has no component.
Obtainable like vanilla (table, trades, loot); curses only from loot and fishing.

| # | Id | Item | Max | Effect | Source |
|---|----|------|-----|--------|--------|
| 1 | `illagers_bane` | sword, axe | V | +2.5 damage per level against illagers; exclusive with the damage set | Enchanted!, Enhanced Enchanting |
| 2 | `frostbite` | sword, axe | II | hits freeze and slow the target briefly; exclusive with Fire Aspect | Reforged, Enchanted! |
| 3 | `executioner` | melee | III | bonus damage against targets below 30 % health | Reforged |
| 4 | `ambush` | melee | III | +20 % damage per level against mobs not targeting the attacker | Enchanted!, Enhanced Enchanting |
| 5 | `beheading` | axes | III | 3 % per level chance to drop the mob's (or player's) head | Enchanted! |
| 6 | `frostshot` | bow, crossbow | II | arrows freeze and slow briefly; exclusive with Flame | Reforged, Enchanted! |
| 7 | `quickdraw` | bow | II | faster drawing, full damage kept | Reforged, Enchanted! |
| 8 | `longshot` | bow, crossbow | III | capped damage bonus over long distance | Reforged |
| 9 | `steady_aim` | crossbow | III | less Multishot spread, no extra arrows | Reforged |
| 10 | `replenish` | hoe | I | harvests ripe crops and replants with seeds from the inventory | Reforged, Enchanted! |
| 11 | `auto_smelt` | pickaxe | I | drops smelted like in a furnace; exclusive with Silk Touch; rare | Reforged, Enchanted! |
| 12 | `vein_miner` | pickaxe | III | while sneaking 4/8/12 connected ores more, normal durability; exclusive with Silk Touch | Reforged |
| 13 | `steadfast` | leggings | III | less knockback, never immune | Reforged |
| 14 | `cushioning` | chestplate | III | less damage from flying into walls | Reforged, Enchanted! |
| 15 | `featherstep` | boots | III | movement sometimes causes no vibration | Reforged |
| 16 | `silk_step` | boots | I | no farmland trampling, big dripleaf does not tilt | Enchanted!, Reforged |
| 17 | `last_stand` | chestplate | III | brief Resistance at critical health, long cooldown | Reforged |
| 18 | `smartstop` | elytra | I | sneaking brakes in flight | Enchanted! |
| 19 | `glider` | elytra | III | slightly slower descent without rockets; very rare | Reforged |
| 20 | `counterguard` | shield | II | a successful block strengthens the next melee hit briefly | Reforged |
| 21 | `fragility_curse` | durability | I | more durability loss | Enchanted! |
| 22 | `irreparability_curse` | durability | I | cannot be repaired | Enhanced Enchanting |

E6 values (built 2026-12-13, numbers after the reference mods where they have them): Illager's Bane +2.5 per
level against `#minecraft:illager`; Frostbite/Frostshot 60 frozen ticks per level (at most fully frozen) plus
Slowness I for 1.5 s per level (own effect type `true_enchanting:freeze`); Executioner +1 damage per level below
30 % health (condition `true_enchanting:health_below`); Ambush ×1.2/1.4/1.6 against mobs not targeting the attacker
(condition `true_enchanting:not_targeting_attacker`); Beheading 3 % per level for zombie, skeleton, wither skeleton,
creeper, piglin and player heads, killed by a player, added to the death drops (Fabric loot event, no head twice);
Quickdraw draws 15 % faster per level (bow power, pull animation and zoom); Longshot +0.5 per level at 16–32 blocks
and +1 per level from 32 blocks (condition `true_enchanting:attacker_distance`); Steady Aim −2.5 Multishot spread per
level (10 → 2.5 at III). All nine are in `#minecraft:non_treasure` (table, trades, loot like vanilla).

E7 values (built 2026-12-13): Replenish replants a ripe crop (wheat, carrots, potatoes, beetroot, nether wart)
with one seed from the inventory; Auto Smelt uses the game's smelting recipes on block drops (rare, not with Silk
Touch, no furnace experience); Vein Miner mines 4/8/12 connected ores of the same block (`#c:ores`) while
sneaking, each like a normal break; Steadfast +0.1 knockback resistance per level; Cushioning protection 3 per
level against flying into walls; Featherstep 25 % per level that a footstep causes no vibration; Silk Step stops
farmland trampling and big dripleaf tilting; Last Stand Resistance II for 2/3/4 s at a quarter health, 60 s
cooldown; Smartstop slows gliding to 90 % per tick while sneaking (client side, where vanilla computes flight);
Glider keeps 98/96/94 % of the sinking speed per tick; Counterguard Strength I for 1.5/3 s after a shield block
(simplified from "next hit"); Curse of Fragility doubles durability loss; Curse of Irreparability blocks anvil
repair (material or second item) and grindstone combining, not with Mending. The two curses are only in loot and
fishing (`#minecraft:curse`, `treasure`, `on_random_loot`).

`auto_smelt` and the Pickaxe Heater of True Accessories do not stack (smelted drops are not smelted again).
The 18 optional enchantments and the rejected ones are listed in the owner doc; none is built unless the owner
adds it.

### 3.6 Enchanted book look (E8) – dropped (owner decision 2026-12-18)
Not built. Own book textures per enchantment (BEB plus 15 drawn ones) and a number of enchantments on the book
were shown as pictures and rejected: a per-enchantment look confuses on books with several enchantments, the
number looks bad. Enchanted books keep the vanilla look.

### 3.7 Visible effects (E9, last feature package)
Fire Aspect: burning blade (animated overlay layer, a few sparks in third person); Flame: burning bow string and
nocked arrow; then Frostbite/Frostshot rime; optional soft glow for all enchanted items (default off). No shaders
(works with Sodium/Iris). Per-effect settings.

## 4. Not in scope (owner 2026-12-12)
- Anvil changes: vanilla stays (no "Too expensive" removal, no repair cost tooltip).
- Free choice of enchantments (Enchanting Infuser style).
- Icons and colours in the tooltip: built in E10 (owner 2026-12-19).

## 5. Settings (True Core ManagedConfig, True settings screen)
Client: descriptions on books, descriptions on equipment (Shift / always / never), visible effects.
Server: reroll cost, items stay in the table, level choice, grindstone disenchanting and cost, Enchanter Fix.
Each package adds its own settings.

## 6. Technical notes
- Client/server split; server validates every packet (reroll, level choice).
- Mixins only where Fabric API has no hook; each with a justification comment. Exact 26.3 hooks are checked
  with the api-dump workflow before each package.
- Enchantments as data (DataGen) like True Combat.

## 7. Packages
| Package | Content | Owner check |
|---------|---------|-------------|
| E0 | spec, status file, mod skeleton, shared-file entries, client game test | together with E1 |
| E1 | descriptions (3.1) | books and equipment, with and without Shift, DE/EN |
| E2a | table: reroll button, descriptions on hints | rerolling, costs, hint text |
| E2b | table: items stay + float | leaving items, breaking the table |
| E3 | table: choose the enchanting level | level choice |
| E4 | grindstone disenchanting | item + book, multi-book + book, curses, cost |
| E5 | Enchanter Fix | decorations between table and shelves |
| E6 | enchantments 1–9 (weapons, ranged) | each enchantment |
| E7 | enchantments 10–22 (tools, armour, elytra, shield, curses) | each enchantment |
| E8 | ~~book look (3.6)~~ dropped 2026-12-18 | – |
| E9 | visible effects (3.7) | first and third person, Sodium/Iris |
| E10 | icons and colours in names (owner 2026-12-19: yes) | tooltip look |
| E11 | icon 128 px, changelog, benchmark, CurseForge text, release check | full test |

## 8. Tests
Unit tests (description values, grindstone result, tier score), server game tests (from E2: table, grindstone,
Enchanter Fix, each enchantment), client game test entering a world (tooltips, screens).

## 9. Owner decisions 2026-12-12
1. Core selection of 22 enchantments: yes. 2. Obtainable like vanilla, curses only from loot: yes.
3. Keep `auto_smelt` next to the Pickaxe Heater: yes. 4. Level choice: the slider sets how many bookshelves count, all three offers follow (2026-12-13, replaces variant a); the result stays random.
5. Descriptions: books always, equipment on Shift: yes. 6. Grindstone cost 1 level per enchantment: yes.
7. Enchanter Fix only for non-full blocks: yes. 8. Visible effects: at the end, Fire Aspect/Flame first, then
frost and optional glow. 9. Anvil: **no** – vanilla stays. 10. Book textures: later. 11. Items stay in the
table: **yes**. Icons and colours: postponed. The gamble at the table stays – no wanted-enchantment choice.

## 10. Open questions
1. "Show all enchantments of an offer" (instead of the vanilla hint): the owner did not understand the proposal.
   Recommendation now: **do not build it**, because together with the reroll button it would let players reroll
   until the wanted enchantment shows – against the decision that the gamble stays.
2. ~~Book look (E8)~~ decided 2026-12-18: dropped, books stay vanilla.
