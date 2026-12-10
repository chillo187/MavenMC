# Specification: True HUD – Inspector and Pick-up Notifier

- **Status:** Approved by the owner on 2026-12-10 with deviations D1–D5 and the InspectorProvider proposal; decisions in section 6.
- **Part of:** True HUD (`true_hud`), spec `docs/specs/TRUE_HUD.md`; new modules in the same editor/settings.
- **References (owner rule 2026-12-09: follow them closely; every deviation is listed with the original
  behaviour, our proposal and the reason – only for performance or a clearly better solution):**
  - **Jade** (Snownee, NeoForge 26.4.1) – block/entity inspector ("what am I looking at").
  - **Jade Addons (Fabric)** 26.0.1 – checked for transferable updates (section 4).
  - **Pick Up Notifier** (Fuzs, Fabric 26.3.0) – pick-up list.
  - **Loot Journal** (Obscuria, Forge 1.20.1) – extra pick-up ideas (later package).
- **Licences:** cleared by the owner (2026-12-09); the code is still written by us.

## 1. Inspector (module `true_hud:inspector`) – reference Jade

### 1.1 Behaviour (as in Jade)
| Feature | Jade | True HUD |
|---|---|---|
| Target | block, entity or fluid under the crosshair; fluids "any" by default | same |
| Display mode | `TOGGLE` default (always shown, a key switches it off/on), also `HOLD`, `LITE` | always shown, switch off with the eye in the HUD editor; no key (owner decision 2) – **deviation D1** |
| Place | top centre (x 0.5), scale setting, background alpha 0.7 | top centre, movable/scalable in the HUD editor like every module |
| Header | icon (pick-block item), target name, mod name | same |
| Registry id, coordinates, distance, block face, block states | optional, off by default | not taken over (owner decision 7: tools for modders, no use for Vanilla++) |
| Breaking progress | bar while mining | same |
| Harvest tool | tool icon + ✔/✘ "can harvest" | same |
| Crop growth, stems, saplings | "Growth: x %" / "Mature" | same |
| Redstone (power, repeater delay, comparator mode) | yes | same |
| Note block, beehive (honey, bees), jukebox, lectern, shelf, command block | yes | same (client-known parts in package I2, server parts in I3) |
| Enchantment power (bookshelves) | yes | same |
| Entity health | hearts or "x / y" for many hearts | same |
| Entity armor | armor value | same |
| Mob growth, breeding cooldown, next drop (egg, scute) | yes | client-known parts I2, timers from the server I3 |
| Horse stats, villager profession and restock, zombie villager conversion, animal owner, pet armor | yes | profession/pet armor I2 (client knows them), owner name/timers I3 |
| Container contents (chest, furnace, brewing stand, item frame, armor stand) | needs Jade on the server | package I3 (optional server part) |
| Entity effects | needs the server | I3 |
| Hide in GUIs, hide from player list | yes | hidden while a screen is open (like every module) |
| Boss bar overlap | options: nothing / hide boss bar / hide tooltip / push down tooltip | push the inspector below the boss bars (one of Jade's options) |
| Extended reach | up to 20 blocks (setting) | vanilla reach only – **deviation D2** |
| Themes, profiles, text-to-speech, narration | yes | not in this step (later, if wanted) |

### 1.2 How Jade works and how we do it
- **Target.** Jade runs its own ray trace (`overlay/RayTracing`) every tick, also to support extended reach and
  fluids. **D2 / performance:** we read the game's own `minecraft.hitResult` (computed every frame anyway) and
  add one cheap fluid-only ray trace per tick, and only while the target is air or not a fluid. Same result
  within vanilla reach, half the work.
- **Updates.** Jade rebuilds its tooltip every tick. **D3 / performance:** we rebuild the lines only when the
  target, its block state or a watched value (progress, health) changes; the drawing per frame creates no
  objects (same rule as all True HUD modules).
- **Server data (I3).** Jade asks the server for extra data (`RequestBlockPacket`, `RequestEntityPacket`) at most
  every 250 ms (`ObjectDataCenter`), the server checks `blockInteractionRange` and `isLoaded` before it answers.
  We do exactly that (max. 4 requests/s, only for the current target, range and loaded check on the server).
- **Mixins.** Jade uses 13 mixins (e.g. boss bar, fog, item rendering, key mappings, creative screen). **D4:** our
  plan needs none for the inspector (Fabric HUD API + `hitResult`); boss-bar push-down uses the public boss
  bar count via one read-only accessor mixin (approved 2026-12-10).
- **Extension point.** Jade has a plugin API (`IWailaPlugin`, providers per block/entity). We add the same idea to
  the existing True HUD API: `InspectorProvider` (block/entity → lines), registered in the `true_hud`
  entrypoint, so True mods can add lines (e.g. True Backpacks: backpack contents). EIGENER VORSCHLAG – the
  extension point itself follows Jade, the True-mod use is ours.

## 2. Pick-up Notifier (module `true_hud:pickups`) – reference Pick Up Notifier

### 2.1 Behaviour (as in Pick Up Notifier, defaults in brackets)
| Feature | Pick Up Notifier | True HUD |
|---|---|---|
| What is shown | items (on), experience (on, as value), picked-up arrows (on) | same |
| Disable in creative | option (off) | same |
| Hidden items list | option (empty) | same, edited in the settings |
| Place | bottom right, offset 8/4, list up to half the screen height | flush in the bottom right corner (owner decision 4, changed 2026-12-10), movable in the editor |
| Entry | icon (on), item name (on), amount as text (`TEXT`; also sprite/both/off), single count shown (on), inventory total (off), rarity colour (on) | same |
| Background | `CHAT` (also none / tooltip) | same three styles |
| Combine entries | `EXCLUDE_NAMED` (also always / never) | same |
| Display time | 80 ticks (4 s) | same |
| Leaving | slide out vertically in 20 ticks, fade out (on) | slide out (same); fade only the text and background – **deviation D5** |
| Scale | setting | per-module size in the editor |
| Partial pick-ups | needs the mod on the server (server sends the exact amount when the inventory was nearly full) | client-only first (vanilla amount); server part optional later together with I3 |

### 2.2 How Pick Up Notifier works and how we do it
- **Detection.** A client mixin on `ClientPacketListener.handleTakeItemEntity` reads the vanilla packet
  (item entity id, collector id, amount) and looks the entity up in the client level. Works on vanilla servers.
  We do the same – it is the only reliable client-side source; one mixin, justified in the code (Fabric API has
  no event for it; checked against the real 26.3 classes before implementing).
- **Other players.** The vanilla packet is also sent when other players pick something up nearby; we only show
  the own pickups (owner decision 5, as Pick Up Notifier).
- **Fading.** Pick Up Notifier adds 4 render mixins to draw item icons transparently. **D5 / performance and
  robustness:** no render mixins; the icon slides out, text and background fade. Looks nearly the same, no
  conflicts with other render mods.
- **Storage.** Entries live in a map keyed by item (combine) and are removed after their time. We use a small
  fixed ring buffer (max. visible entries) – no growing collections, no allocation while drawing.

## 3. Loot Journal ideas (package P2, after the basics)
From Loot Journal, only what fits the Pick Up Notifier look: "pulse" when an entry gets more, one combined
"Various items" entry when too many arrive at once, abbreviated numbers (1000 → 1K), filters by item / tag /
mod, "hide common items". Not planned: themes and sounds (owner decision 6: later), other players' pickups
(decision 5: no).

## 4. Jade Addons (Fabric) – result
Adds support for other mods (Create, Lootr, Modern Industrialization, Supplementaries, Artifacts) and one
general option: Jade only works while a configured item is held or worn. The mod supports are not relevant for
MavenMC; the item requirement is not taken over (owner decision 3). Nothing else to transfer.

## 5. Packages
| # | Package |
|---|---|
| I1 | Inspector module: target from `hitResult` + fluid trace, header (icon, name, mod), health/armor for entities, boss-bar push-down, editor/settings integration, client game test |
| I2 | Client-known details: breaking progress, harvest tool, growth, redstone, note block, beehive, jukebox, lectern, shelf, enchantment power, profession, pet armor |
| P1 | Pick-up module: packet mixin, items/XP/arrows, combine, display time, slide out + fade, background styles, rarity colour, hidden items, creative switch, client game test |
| I3 | Optional server part, split into small steps (2026-12-10): **I3a** container contents (done: request max. 4/s, range + loaded check, unopened loot hidden); **I3b** entity data (done: effects, owner if online, growth / breeding time, next chicken egg; zombie villager cure time and armadillo scute time via two read-only accessors, approved 2026-12-10); **I3c** exact partial pick-up amounts (done: the game sends no pick-up packet when only part of a stack fits; one read-only mixin on `ItemEntity.playerTouch` reports it, like Pick Up Notifier) |
| P2 | Loot Journal ideas (section 3) – done 2026-12-10: pulse, "Various items" (default after 6 new entries at once), short numbers, filters by tag (#) and mod (@), hide common items |
| API | `InspectorProvider` in the True HUD API + guide – done 2026-12-10 (`registerInspectorProvider`, lines for blocks and entities, called on target change and once per second, failing providers switched off) |
Benchmark (inspector + pickups visible) like section 4 of `TRUE_HUD.md`; target below 0.1 ms per frame each.

## 6. Owner decisions (2026-12-09)
1. Inspector and pickups first without a server part; container contents etc. later as package I3.
2. Inspector always shown, switch off in the editor, no key binding.
3. No "only with a certain item" requirement (Jade Addons option).
4. Pickups bottom right above the hotbar area; changed 2026-12-10 (owner check): flush in the bottom right corner.
5. No pickups of other players.
6. Themes and sounds (Loot Journal) later.
7. (2026-12-10) No registry id, coordinates, distance, block face or block states in the inspector.

## 7. Deviations summary (for approval)
- **D1** No toggle key (Jade: key toggles, default shown) – owner decision 2.
- **D2** Vanilla reach only, no own ray trace (Jade: own ray trace, extended reach up to 20) – performance.
- **D3** Lines rebuilt only on change (Jade: every tick) – performance.
- **D4** Inspector without mixins except one read-only accessor for the number of boss bars (Jade: 13 mixins) –
  robustness, fewer conflicts. The accessor was approved by the owner on 2026-12-10 (26.3 has no public way).
- **D5** Pickups: icon slides out, text/background fade; no render mixins (Pick Up Notifier: 4 mixins for
  transparent icons) – performance and robustness.
