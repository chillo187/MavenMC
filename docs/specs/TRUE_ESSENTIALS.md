# Specification: True Essentials

- **Status:** first version complete (owner 2026-12-12): packages 1.0 (E1–E6), 2.0 (B1–B5) and 3.0 (G1–G3) built and checked
  by the owner. Later: inventory trash can, tooltip rework (own project of the owner), icon before release.
- **Mod:** True Essentials, id `true_essentials`, package `net.mavenmc.essentials`, folder `minecraft/mods/essentials`.
- **Chat:** True Essentials (own chat).

## 1. Goal and owner rules
A collection of quality-of-life features (Vanilla+ to Vanilla++) taken from several reference mods, for singleplayer, games
with friends, own servers and foreign servers (2026-12-09).

- Before every feature the owner gets: which function, how the reference does it, how we would do it. He decides, then it is
  built (2026-12-10).
- No 1:1 copies; better performance and code quality where possible. Many settings, on/off where useful. Compatible with
  other mods and above all with every True mod.
- Licence questions are handled by the owner. Missing reference files: ask him for the jar.

## 2. Features and order
"Foreign server" = works when the server does not have the mod.

| # | Feature | Reference | Foreign server | State |
|---|---|---|---|---|
| **1.0** | **Inventory management** | | | |
| E1 | Sort, transfer matching, transfer all | ClientSort | yes, with clicks | built |
| E2 | Mouse tweaks (only what vanilla lacks, section 4) | Mouse Tweaks | yes | built |
| E3 | Auto refill | Stack Refill, Hotbar Auto Fill | yes | built; worn backpack as last source (with True Backpacks) |
| E4 | Item highlighter | Item Highlighter | yes | built; True HUD's pick-up list is a different display |
| E5 | Easy shulker boxes | Easy Shulker Boxes | partly (preview client only) | built; shares the mouse wheel with E2 |
| E6 | Potions, stews and soups stack to 16 | – | no | built; stack sizes decided by the server |
| later | Inventory trash can | – | no | later (owner 2026-12-10) |
| **2.0** | **Building and decoration** | | no, except display parts | |
| B1 | Invisible item frames (glass pane) | Invisible Frames, Simple Frames | yes (server only) | built; reworked 2026-12-11 |
| B2 | Free ladders, climbable upright chains, extend both downwards | owner's idea (free ladders), Climbable Chains, Hanging On | no | built |
| B3 | Fences, walls, panes and bars connect | Better Walls | no | built |
| B4 | Armor stands with arms and the 13 Bedrock poses (no turning) | Better Armorstands, Armor Stand Poses | yes (server only) | built |
| B5 | Chiseled bookshelf contents, (chiseled) bookshelves of every wood, glint for enchanted books | Chiseled Bookshelf Visualizer, Handy Bookshelf, Variant Bookshelves | no | built |
| **3.0** | **Gameplay** | | mostly yes | |
| G1 | Food values, port of AppleSkin (includes the owner's "overeat") | AppleSkin | mostly yes (exhaustion needs the server mod) | built |
| G2 | Armor limit 40; armor and hearts above 20: Classic / Compressed / Golden | owner's idea (ArmorBarCap) | display yes, limit no | built |
| G3 | Loot beams (port of Loot Beams by Vitral 0.1.3, plus LootBeams 3.6.1 / 1.2.6) | Loot Beams (Vitral), LootBeams (EnsoX) | yes | built |

Decisions for later packages (owner 2026-12-10):
- **Armor stands:** no turning at all for now (the reference turns them with R, which is True Combat's sheath key). A stand
  keeps the direction it was placed in.
- **Golden armor bar:** the vanilla armor limit of 30 is raised to **40**, so all ten icons can turn gold.
- **Free ladders** and **ArmorBarCap** are names by the owner for the function, not existing mods.
- **Durability tooltip and tooltip overhaul** are not part of these packages: the owner plans a separate tooltip rework.
  **Remind him at the end.**
- Bookshelf contents: True HUD's inspector also lists shelves – coordinate before building it twice.

## 3. Package E1 – sort and transfer
### 3.1 Behaviour
| Function | Reference (ClientSort) | True Essentials |
|---|---|---|
| Sort key | middle mouse button, acts on the inventory under the mouse | **R**; sorts the open container, otherwise the player inventory, wherever the mouse is |
| Buttons | one per operation, right-click opens an editor | sort, transfer matching, transfer all, for both sides; each can be switched off |
| Order | creative search tab; Shift/Ctrl/Alt = amount / name / id | same four orders as a setting, creative by default |
| Hotbar | scope setting | not sorted and not moved out by default, setting |
| Transfer matching | moves items whose type lies on the other side | same (same item with the same data) |
| Transfer all | moves as much as fits | same |
| Server with the mod | client sends a slot mapping, server checks and applies it | client sends only the wish and the item order, the server does all moves itself |
| Server without the mod | timer thread sends one click after the other | clicks in the game tick (default 3 per tick, setting 1–20) |

- R works only when nothing else used the key press, so typing in the anvil, the recipe book or the backpack name is safe. In
  the world R stays True Combat's sheath key. The key can be changed, also to a mouse button.
- **Storage** is the largest group of at least nine slots of one container (or a hopper). Crafting grids, furnaces and similar
  are never sorted.
- **Server menus:** chest screens with their own title that were not opened at a block or entity are left alone (shops and
  warp menus of foreign servers); the mod Sorted has the same protection.
- **Creative inventory:** only the key, only in the inventory tab, only with the mod on the server.
- **True Backpacks:** R presses the sort button of the backpack screen (menu button id 1, no code dependency), also when the
  backpack is renamed (a backpack screen never counts as a server menu). No extra buttons there.
- **Taking items out** (matching or all) fills the main inventory; the hotbar is only used when the inventory has no room
  (owner 2026-12-10). Single Shift-clicks stay vanilla (hotbar first). Class `TakeOut`, same code on server and client.

### 3.2 Technique
- `SortPlanner` (pure numbers, unit-tested with 20,000 random inventories) decides the next click; `MenuSorter` does it on a
  menu. Server and client use the same code; the server runs it in one go and sends only the result.
- Every move is a normal menu click, so rules of the menu apply (locked slots, refused items, other mods) and items can't be
  lost or duplicated. Swaps with bundles use the right button, otherwise items would end up in the bundle.
- One client mixin: `AbstractContainerScreen.keyPressed` (return) and its position. Shared target with the read-only accessors
  of True Accessories and True Backpacks.
- While clicks are running, mouse clicks in the screen are ignored; closing the screen ends the action.

### 3.3 Tests
Unit tests (planner), server game tests (order, bundles, hotbar/armor, transfers, bad requests, crafting grid, full double
chest with time), client game test with real keys and clicks (chest, all buttons, click mode, closing while sorting, server
menu, own inventory, anvil, creative, backpack; with True Backpacks, True Accessories and True Combat loaded).

## 4. Package E2 – mouse functions (only what vanilla lacks, approved 2026-12-10)
Checked in the 26.3 code of `AbstractContainerScreen` (2026-12-10):

| Mouse Tweaks function | Vanilla 26.3 |
|---|---|
| Right-drag places one item per slot | **has it**; only the second pass over the same slot is missing |
| Left-drag with an item collects equal items | **nearly**: double click collects all equal items |
| Shift + left-drag moves every stack passed over | **missing** (vanilla: Shift-click single stacks, Shift + double click all equal ones) |
| Mouse wheel moves single items between the inventories | **missing** (the wheel only selects bundle contents) |

Built: only the two missing functions, each with an on/off switch, on every server (normal clicks, client only).

- **Shift + left-drag:** every stack the mouse passes gets a Shift-click. The movement between two frames is checked every 6
  pixels, so fast movements skip no slot. Crafting and trading results are left out (the reference includes them).
- **Mouse wheel:** over a stack, one step moves one item. Down puts it on the other side, up fetches one of the same kind from
  the last stack there; direction setting normal / inverted / by position (as in the reference). Between container and
  inventory, in the own inventory between main inventory and hotbar. Items for the player go into the main inventory first.
- Not while something is on the cursor (the reference swaps it out), not in the creative inventory, not in server menus,
  not in machines (furnace, crafting). Over bundles the wheel keeps selecting the content; shulker boxes follow with E5.

## 5. Package E3 – auto refill (approved 2026-12-10)
When the last item of a hand is gone, the next one comes from the inventory. References: Stack Refill (server mod), Hotbar Auto
Fill (client mod). Ours runs on the client with one normal click (swap), so it works on every server; not in creative mode.

| Case | Setting (default) |
|---|---|
| last block or item placed, used, eaten, thrown; last empty bottle filled | `refillItems` (on) |
| tool, weapon or shield broke; trident thrown | `refillTools` (on) |
| last item dropped with the drop key | `refillDropped` (**on**, owner decision, as in Stack Refill) |
| bucket filled or emptied | `refillBuckets` (on) |
| also search the other hotbar slots | `refillFromHotbar` (**off**, owner decision) |

- Both hands. Source: exactly the same item (with the same data). Tools: the same item, preferably with the same enchantments.
- Bowls, bottles and buckets left in the hand go to the place of the new item, or onto others of their kind.
- An empty hand alone is no reason (hand swap, True Combat's sheath, commands). `AutoRefill` remembers the game's signals for
  one second: Fabric's use events, the break event of the server (mixin `LocalPlayer.handleEntityEvent`) and the drop key (mixin
  `MultiPlayerGameMode.dropItem`). Per tick only the two hand stacks are compared; the inventory is searched only after a signal.
- After a refill the server may still send the old content of the hand once (more often with a slow connection). The old content
  only counts as a new use when it stays for more than five ticks.
- **Worn backpack (owner 2026-12-10, built 2026-12-11):** when the inventory has nothing and the hand slot is empty, the client
  sends True Backpacks' payload `true_backpacks:refill_from_backpack` (slot, template); its server moves one matching stack.
  Setting `refillFromBackpack` (on). Optional integration, only when True Backpacks is installed on both sides.

## 6. Package E4 – star on new items (approved 2026-12-10)
A stack that was newly picked up from the ground gets an animated star in the inventory and on the hotbar. Reference: Item
Highlighter. Client only, works on every server.

| Setting | Default |
|---|---|
| `highlightNew` | on |
| `markerColor`: gold, white, cyan, red, color of the item name | gold |
| `markerCorner`: top left, top right (amount and durability bar are at the bottom) | top left |
| `markerOnHotbar` | on |
| `clearOnHover`: mouse over the item | on |
| `clearOnSelect`: hotbar slot selected | on |
| `clearOnClose`: inventory closed | off |

- Only new stacks: a stack that merely grows gets no star. Items from chests, crafting, auto refill, commands get none either.
- The star belongs to the item and moves along when the inventory is sorted or the item is moved by hand. It is gone once the
  item goes into a container, and after leaving the world.
- The sign is the game's own "item taken" packet (mixin `ClientPacketListener.handleTakeItemEntity`, read-only, the same place as
  in True HUD). For one second after it the slots are watched for that item. Without stars or pick-ups nothing runs per tick.
- **True Backpacks (owner request 2026-12-10):** items picked up into the worn backpack (full inventory, magnet module) get the
  star in the backpack screen; it moves between backpack and inventory like elsewhere. Optional integration: compiled against
  the True Backpacks jar, used only when it is installed. Backpacks opened from the hand show no stars.
- The star is drawn at 90 % of its 9-pixel texture (owner request 2026-12-10).
- The star is a white animated texture (`marker/star`) tinted with the color, so resource packs can replace it.

## 7. Package E5 – shulker boxes from the inventory (approved 2026-12-11)
Reference: Easy Shulker Boxes (needs the mod on client and server). Shulker boxes are used like vanilla bundles, the ender
chest item optionally too.

| Setting | Default | Needs the server mod |
|---|---|---|
| `boxClicks`: left click puts the held item in, right click takes the selected stack out; also with the box held | on | yes |
| `boxPreview`: contents as a 9 × 3 slot grid in the box's color, the vanilla text list left out | on | no |
| `boxWheel`: the wheel over a box selects the stack that comes out next (instead of E2's wheel) | on | no |
| `boxDrag`: hold a box and drag it over slots, all of them go in | on | yes |
| `singleWithControl`: with Ctrl (Cmd on Mac) one item instead of the stack | on | yes |
| `boxFillBar`: bar under shulker boxes, blue, red when full | on | no |
| `boxInsertHint`: plus on boxes the held item fits into, gold if that item is already inside | on | yes |
| `enderChest`: any ender chest item gives access to the own ender chest | **off** (owner decision) | yes |

- Clicks with boxes are sent to the server (`BoxActionPayload`), which checks the menu, the slot and the box again and moves
  the items; the game's own click is cancelled (Fabric's screen mouse events). Vanilla clients and servers without the mod
  keep the vanilla clicks. Two of the same item still stack as usual; a box that does not take the item swaps as usual.
- No shulker box into a shulker box (vanilla rule `canFitInsideContainerItems`); the ender chest takes everything.
- The client does not know the ender chest contents: players who switch the option on tell the server, which sends the
  contents once and then whenever they change (checked once a second, only for these players).
- Sounds of the bundle (insert, remove, fail).
- Mixins: `ItemStack` (tooltip image and fill bar, client only), `AbstractContainerScreen.init` (wheel action, as vanilla adds
  the bundle one) and `extractSlot` (hint).

## 8. Package E6 – stackable potions and stews (approved 2026-12-11)
References: Stackable Potions (potions, splash and lingering potions to 16, one-second throw cooldown) and Suitably
Stackable Stew (the four stews to 16).

| Setting | Default |
|---|---|
| `potionStackSize`: potions, splash and lingering potions, water bottles (1–64) | 16 |
| `stewStackSize`: mushroom stew, rabbit stew, beetroot soup, suspicious stew (1–64) | 16 |
| `throwCooldown`: ticks after throwing a splash or lingering potion (0–100, 0 = none) | 20 |

- **The server decides:** it reads its own config (the config is now loaded by the common part) and sends the values to
  every client with True Essentials (`StackSizesPayload`, on joining and after a change). A client on a server without the
  mod keeps vanilla's 1, so client and server never disagree. In singleplayer the player's own setting counts.
- Mixin on `ItemStack.getMaxStackSize` (only these seven items, only when no stack size is set on the stack itself).
- Eating or drinking from a stack: vanilla's use remainder puts the bowl or bottle into the inventory.
- The cooldown starts after the throw (mixin on `ThrowablePotionItem.use`), one per item (splash, lingering).
- The brewing stand keeps one potion per slot also for hoppers (`BrewingStandBlockEntity.getMaxStackSize(ItemStack)`);
  its own potion slots already allow only one.
- Known issue: stacks of more than one potion or stew stay in a world when True Essentials is removed; vanilla then
  treats them as single items that happen to have a larger amount.

## 9. Packages B1 to B3 – building (approved 2026-12-11, built together on the owner's wish)
Settings in the category "building", all on by default. On a server its own file counts; the server sends the rules for
B2 and B3 to clients with True Essentials (`BuildRulesPayload`), because climbing and block shapes are also predicted on
the client. On servers without the mod everything stays vanilla.

**B1 – invisible item frames** (references: Invisible Frames – glass pane; Simple Frames – empty frames show up). Only on
the server, with vanilla's own frame invisibility, so friends without the mod use them too.
- Shift + right click with a glass pane (any colour) on a frame holding an item: the frame hides, the pane is used up and
  "sits in the frame" (entity tag `true_essentials.glass`). Normal and glow frames.
- **Everything else stays vanilla (owner rework 2026-12-11):** no lock, no honeycomb or shears, no Shift + left click.
  Taking the item out, turning it and breaking the frame work as in vanilla.
- A hidden frame without an item shows up, so it is never lost; with an item it hides again (mixin on `ItemFrame.setItem`).
  A broken hidden frame also drops its pane.
- Known: with True Combat a left click on a frame started a combat attack instead of vanilla's (frame not hit, item not
  popped) – True Combat's attack click also replaces clicks on non-living entities; request in `docs/status/TRUE_ESSENTIALS.md`.

**B2 – climbing** (references: the owner's "free ladders"; Climbable Chains data pack – chains in `#climbable`; Hanging On
– climbable chains, Shift + right click places more chains below).
- Free ladders: a ladder also holds standing on a block with a solid top or on a ladder with the same facing, or hanging
  under one; it falls when that support goes (mixins on `LadderBlock.canSurvive` and `updateShape`).
- Upright chains (axis Y, iron and copper) are climbed like ladders; lying chains are not (mixin on
  `LivingEntity.onClimbable`, because the vanilla tag cannot be switched at run time and covers lying chains too).
- Shift + right click with ladders or chains on a ladder or upright chain puts the next one at the free lower end of the
  column (at most 64 blocks down, checks build rights and that the new one holds).

**B3 – connections** (reference: Better Walls). Fences join walls, all other fences (wood with nether brick) and panes or
bars; walls, panes and bars join fences. Mixins on `FenceBlock.connectsTo`, `WallBlock.connectsTo`,
`IronBarsBlock.attachsTo`. Existing builds change only when a neighbouring block is updated.

## 10. Package B4 – armor stands (owner 2026-12-11: "weiter mit B4")
Reference: Better Armorstands (all 13 Bedrock poses, arms on every stand, Shift + right click with an empty hand for the next
pose, turning with R, shears for the base plate, own texture). Built: arms and poses. **Not** built: turning (owner decision
2026-12-10, a stand keeps the direction it was placed in), shears/base plate (owner wants no extra tools, 2026-12-11), own
texture (vanilla look stays).
- Every armor stand placed from the item gets arms (mixin `ArmorStandItem.useOn` at `addFreshEntityWithPassengers`); stands
  that already exist keep theirs. Setting `armorStandArms`.
- Shift + right click with an empty main hand: next of the 13 Bedrock poses (default, no pose, solemn, athena, brandish,
  honor, entertain, salute, riposte, zombie, can-can A, can-can B, hero), arms shown, the pose name in the action bar.
  A stand in a pose of its own starts with the first. Setting `armorStandPoses`. Other clicks stay vanilla.
- Angles from Mojang's Bedrock resource pack (`bedrock-samples`, `animations/armor_stand.animation.json`); the Bedrock
  default pose has exactly Java's default arm and leg angles, so the values are used unchanged.
- Only on the server: friends without the mod use it too (the action bar shows the English name for them).

**Inventory (owner request 2026-12-12):** right click on the base plate opens the stand's inventory (`ArmorStandMenu`,
`ArmorStandScreen`): helmet, chestplate, leggings, boots on the left, live preview of the stand in the middle (follows the
mouse, pose changes show at once), main hand above the off-hand on the right, a button below with the pose name that
switches to the next pose, then the player inventory. Armor slots take only matching armor; an item in a hand shows the
arms; Shift click puts armor in its slot, a shield in the off-hand, anything else in the main hand. Server rule
`armorStandMenu` (synced): only for players with True Essentials, not on markers, stands without base plate or with slots
locked by a map maker (`DisabledSlots`). Shift + right click with an empty hand still switches poses.

## 11. Package B5 – bookshelves (owner 2026-12-11: "weiter mit B5")
References: Chiseled Bookshelf Visualizer (book under the crosshair named, needs the mod on the server), Enchanted Bookshelves
and Handy Bookshelf (enchanted books in chiseled shelves glint; contents synced by a mixin), Variant Bookshelves / Bookshelves+
(a bookshelf for every wood, works with the enchanting table).
- **Sync:** chiseled bookshelves send their books like signs send their text (mixin: `getUpdatePacket`/`getUpdateTag` of
  `ChiseledBookShelfBlockEntity`). Clients without the mod just load the books into their copy.
- **Glint** (`shelfGlint`, rework 2026-12-12 as a port of Handy Bookshelf 2.4.0, MIT): one quad per slot with an enchanted
  book, render type `itemCutoutGlintSpecial` with a mask texture that holds only the books (shelf back cut away); the glint is
  composited in the same pass as on items, glint coordinates in UV3 at entity glint density. No second copy of the slot, so
  no flicker with or without shaders, no grid pattern.
- **Names** (`shelfNames`): below the crosshair the book's name and up to three stored enchantments. True HUD's inspector
  keeps its "books 3/6" line; no overlap.
- **Bookshelves of every wood:** spruce, birch, jungle, acacia, dark oak, mangrove, cherry, pale oak, bamboo, crimson,
  warped (`true_essentials:<wood>_bookshelf`). Like the vanilla one: enchanting power (`#enchantment_power_provider`), three
  books as drop (the block with Silk Touch), axe, strength 1.5, burn like the vanilla shelf (nether woods do not burn).
  Recipe: six planks of the wood and three books. The vanilla bookshelf recipe now takes oak planks only (it took any
  planks, which would clash with the new recipes). Model (rework 2026-12-12, owner: "only the wood"): vanilla's frame
  rows/columns (texture rows 0, 7, 8, 15 and columns 0, 15) from the planks of the wood, the books from vanilla's
  `block/bookshelf` texture (books area only); no overlapping faces, so nothing flickers.
- **Chiseled bookshelves of every wood** (rework 2026-12-12): `true_essentials:<wood>_chiseled_bookshelf`, vanilla's
  `ChiseledBookShelfBlock` and block entity (accessor adds them to its valid blocks), so slots, comparator, hoppers, glint and names
  work as for the vanilla one; drops itself with Silk Touch (as vanilla). Recipe: six planks and three slabs of the wood;
  the vanilla recipe now takes oak only. Model: frame and body from the planks, the six slot insides from vanilla's
  occupied/empty textures (shared slot models `chiseled_bookshelf_slot_<pos>_<state>`).

## 12. Packages G1 to G3 – gameplay (owner 2026-12-11: "fortfahren", tested together with B5)
**G1 – food values** – rebuilt after owner review 2026-12-12 as a port of AppleSkin 26.3-fabric (public domain): tooltip
row of hunger shanks (empty shanks behind, outline when values differ) and a row of small saturation icons, added as an
own line at the end of the tooltip (Shift or always); HUD exhaustion bar behind the hunger bar (AppleSkin texture),
saturation icons over it, flashing preview of hunger/saturation/health of held food (main or off-hand), vanilla shaking
matched with vanilla's random seed, F3 debug line; server syncs saturation, exhaustion and the natural regeneration rule
(players without the mod get nothing). Same hooks as AppleSkin (`Hud.extractFood`, `extractHearts`, tooltip lines).
Settings as AppleSkin's (flash alpha in percent). Not ported: AppleSkin's API events, JEI/REI plugins.
**G2 – armor and hearts above 20** (owner decisions 2026-12-10/12). The armor attribute allows 40 instead of 30 (mixin
on `RangedAttribute.sanitizeValue`, only for armor, as server rule `armorLimit40` sent with `BuildRulesPayload`). Separate
settings `armorDisplay` (default Golden) and `heartDisplay` (default Classic), each Classic / Compressed / Golden:
Classic = more rows directly above (hearts: vanilla's rows); Compressed = one row for the current layer of 20 with "2x",
"3x" left of it; Golden = one row, the second layer as gold outline on the black contour only (sprites
`hud/armor_outline_*`, `hud/heart_outline_*` from vanilla's contour pixels, amber #E08A00 shaded to the bottom (owner choice
2026-12-12, gold was too bright); half icons
without middle line), "3x" label from layer 3 on. Vanilla still draws every icon: `HudMixin` hands it the values of the
visible row (max health local, health arguments, armor local) so rows and armor position stay vanilla's. Absorption
(golden apple) stays vanilla (yellow hearts, shaking). Damage formula is vanilla's.
**G3 – loot beams** – rebuilt after owner review 2026-12-11 ("copy the code, then optimise"): port of Loot Beams 0.1.3 by
Vitral (MC 26.2), combined with LootBeams 3.6.1 and 1.2.6 (EnsoX). Owner decisions: base Vitral, additions 1–6 and
improvements as recommended, names English by default (German only in `de_de`), settings in an own clear screen opened
from True Essentials in True ModMenu (no extra mod menu). Licences are handled by the owner.
- **Beam (Vitral):** three crossed soft planes plus two narrower brighter core planes, scrolling upwards and fading out to the
  top, full bright, `RenderTypes.beaconBeam(texture, translucent)`; glowing circle on the ground (pulses). Textures
  `textures/misc/loot_beam.png`, `loot_beam_halo.png`.
- **Who gets a beam (Vitral):** item table (useful, rare, epic, legendary, item colour or `#RRGGBB`), path prefixes
  (music_disc, diamond, netherite), game rarity (uncommon/rare/epic → tier 1/2/3), enchanted items at least rare, coloured
  names; "every item" gives the rest a white beam. Colour by tier or from the item texture (tint for potions/leather).
- **Rising motes (Vitral):** glowing dust particles in the beam colour (24 blocks, cap 24 per tick at 100 %).
- **Additions:** fade near the item (3.6.1, 3 → 1 block, min 20 %), beam only on the ground or in water (3.6.1), shorter white
  beams (0.65, 3.6.1), name and count when looked at (vanilla name tag), drop sound of valuable items that land (1.2.6,
  off by default), toggle key (unbound).
- **Improvements (own):** item table parsed once per config change instead of per item and frame; settings in the True
  Essentials config (`beams`, `beamItems`); tier colours editable.
- **Screen** `LootBeamScreen` (reworked after owner review): tab Beam has compact controls left and a tall live preview of
  one beam right (drawn like in the world: crossed planes fading to the top, core, ground glow, motes, item at true scale;
  button below cycles the tier); percentages (width, ground glow, motes) are sliders saved on release; switch "Beam" off
  hides only the beam (ground glow and motes stay; owner 2026-12-12). Tab Items: item list with "Add item in hand".
- **Shader support (owner 2026-12-12):** no own effects – every shader pack must apply its own beam and particle effect.
  Beams always use Minecraft's beacon beam render types (Iris: beacon beam program), motes are vanilla dust particles
  (Iris: particle program). Setting `shaderMode` Auto/On/Off: while Iris reports a shader pack in use (API looked up by
  reflection, asked once per tick, no dependency), the core is drawn as the solid beacon layer and the rest as the
  translucent layer, like a vanilla beacon, so packs light it up as a beam; without shaders all translucent (Vitral).
- **Defaults (owner 2026-12-11):** every item, by tier, range 48, height 1, width 20 %, ground glow 25 %, motes 100 %, all
  switches on except drop sound.
- Client only; works on any server.
