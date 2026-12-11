# True Backpacks – specification (draft)

_Status: draft 2026-12-05, waiting for the owner's answers to the open questions (section 9)._
_Owned by the True Backpacks chat (see `docs/status/README.md`)._

## 1. Goal
Backpacks for more inventory space that fit the vanilla look: craft one, put items in, wear it on the back,
upgrade it later without losing its contents. Mod id `true_backpacks`, Java package `net.mavenmc.backpacks`.

## 2. References and licences
| Mod | Licence | How we may use it |
|-----|---------|-------------------|
| Inmis (Fabric, Draylar) | MIT | may read the source; ideas: tier ladder, opening the first backpack by key, wearing |
| Traveler's Backpack (Fabric/NeoForge) | LGPL-3.0-only | public information only, no code copied (LGPL would spread); ideas: worn 3D backpack, tier upgrades at the smithing table, tool slots |
| Sophisticated Backpacks | changed to All Rights Reserved (old versions GPL/LGPL) | public information only; ideas: function upgrades (pickup, magnet, feeding, sorting) |
| Vanilla bundle | Minecraft | the vanilla reference for item storage in an item |

All textures and models are our own (style like vanilla leather/metal items).

## 3. Proposed scope of 0.1.0 (pending section 9)
- **Backpack item** in tiers (Q1), crafted at the crafting table; higher tiers at the smithing table, contents
  stay (Q2).
- **Open** with right-click while holding it; the screen looks like a vanilla chest with the backpack's rows,
  plus a sort button.
- **Wear it on the back** (Q3) – visible as a 3D backpack on the player (Q9); open the worn backpack with a key or a
  button in the inventory (Q4).
- **Colour** with vanilla dyes (Q7).
- **Safety rules:** no backpack inside a backpack (Q6); contents can never be duplicated (server-authoritative,
  screen closes when the item leaves the player's hands or back).
- **Death:** a worn or carried backpack drops like any item, with its contents inside (Q10).
- **Settings** in the True settings screen (e.g. show the backpack on the back yes/no, sort order).
- **True HUD module** (optional, through the existing module API): free slots of the worn backpack.

Not in 0.1.0 (later packages, Q8): function upgrades (pickup, magnet, feeding, void, crafting grid), placing the
backpack as a block (Q5), ender backpack shared between backpacks.

## 4. Technical outline (development decision, ADR when implemented)
- Contents live **in the item itself** (data component, like vanilla shulker boxes/bundles): no extra world
  data, survives dropping, chests, hoppers and death; capacity per tier is limited so the item data stays small.
- **Back slot:** an own equipment slot handled by True Backpacks (no dependency on Trinkets/Accessories, which may
  not exist for 26.3); stored with the player and synced to clients.
- Client/server split as usual; the server validates every open/close/sort packet.
- Rendering: a render layer on the player model (like True Combat's sheath layer).

## 5. Interaction with other mods
- **True Combat:** sheathed weapons also hang on the player's back (weapon slot, `SheathLayer`). Both on the back
  needs an agreed placement (Q9). Any change on the True Combat side is requested from the True Combat chat, not
  made here.
- **True HUD:** optional module via `docs/guides/TRUE_HUD_MODULES.md`.
- **True ModMenu:** added to the `localRuntime` list for the combined test run.
- **True Core:** no change planned.

## 6. Packages (draft)
| # | Content | Owner check |
|---|---------|-------------|
| B1 | Mod skeleton, backpack items (tiers), crafting recipes, open/close screen, contents in the item, no nesting, tests | craft, fill, close, reopen, drop and pick up |
| B2 | Smithing upgrade keeping contents, dyes, sort button, settings | upgrade and colour |
| B3 | Back slot, wearing, open the worn backpack, 3D model on the back (with True Combat placement) | wear it, look in third person |
| B4 | True HUD module, icon, benchmark, CHANGELOG, internal release 0.1.0 | final check |
| later | function upgrades, block placement, … (Q5, Q8) | – |

## 7. Tests
Unit tests (capacity, nesting rules, upgrade keeps contents), server game tests (open/insert/extract, no duplication
when the item is dropped while open, death drop), client game test that enters a world, opens the screen with
real simulated input and takes a screenshot.

## 8. Performance
Backpack contents are only read when opened or rendered as a HUD module; the back model is one extra render layer.
Measure the render layer and opening time in the benchmark before release.

## 9. Owner decisions 2026-12-05
1. Slot look: standard Trinkets popup on hover over the chestplate slot (no sidebar).
2. Only the back slot; ring/necklace/head slots later in **True Accessories**.
3. Slots per tier: Leather 18, Bamboo 27, Turtle Shell 36, Diamond 45, Netherite 54.
4. Crafting: Leather backpack = 6 leather (top and bottom row), string – iron ingot – string (middle row), like
   Backpacked's recipe. Higher tiers at the smithing table with the tier material (bamboo, turtle scute, diamond,
   netherite ingot); contents stay. Smithing template: none (exact smithing recipe form checked against 26.3).
5. Netherite backpack is fire- and lava-proof like all netherite items.
6. Placed backpack: hoppers in/out, other players may open and mine it (like a chest).
7. Death: the backpack drops with its contents like a normal item.
8. Pickup: matching stack in the backpack first; when the inventory is full, free backpack slots are used too.
9. Side panel and recipe book: opening one closes the other; panel only in the survival inventory.
10. No dyeing.
11. Models: the **EnderPack model by Lupin**, recoloured per tier – used with the author's written permission
    (2026-12-05: use, recolour, modify, distribute, public repository; credit + link required). Own test models
    (compact/vintage/trekking) were rejected by the owner and removed. Credits: mod description, fabric.mod.json
    contributors, `docs/THIRD_PARTY_NOTICES.md`, `tools/backpacks/enderpack/NOTICE.md`.

## 10. Owner decisions 2026-12-06 (B6)
1. The **worn** backpack counts as an extension of the player inventory; backpacks merely carried in the inventory
   do not. The inventory itself is always searched first.
2. Bows and crossbows take ammunition (arrows, crossbow fireworks) from the worn backpack.
3. Pick block (middle mouse button): a block that is not in the inventory but in the worn backpack moves into the
   hotbar and is selected; the hotbar item it replaces goes into the freed backpack slot (a backpack goes to a free
   inventory slot instead). Creative mode is unchanged.
4. Recipe book: counts the backpack items as available and moves missing ingredients out of the backpack.

## 11. Owner decisions 2026-12-07 (B7)
1. Hovering a backpack item shows its contents as a grid of slots (9 per row, one row per 9 slots of the tier), like
   the Shulker Box Tooltip mod; vanilla's text list of the contents is hidden.
2. The tooltip shows "Slot: Back" in gold/yellow and "True Backpacks" in blue italics, like True Accessories.
3. The backpack side panel and the True Accessories sidebar share the place left of the inventory: only one is open
   at a time. Opening the accessory sidebar folds the backpack panel in; the backpack button closes the sidebar via
   `AccessorySidebar.close()` (looked up by name, optional – without it the panel gives way).

## 12. Rework 2.0 – owner decisions 2026-12-08 (supersedes conflicting points above)
Orientation: MrCrayfish's **Backpacked** (LGPL-2.1 – ideas only, no code or textures copied; own GUI art).
1. **No side panel.** The worn backpack opens only with key B; a held backpack with right-click; a placed backpack
   with right-click like a chest. Placing, picking up, wearing and mining stay as before (sections 9–10).
2. **One backpack instead of tiers.** Every backpack has 54 slot positions; it starts with **9 unlocked** slots, the
   rest are locked and unlocked one by one with **experience levels** (hold the mouse button on the next locked slot).
   Cost per slot by row: row 2 = 1, row 3 = 2, row 4 = 3, row 5 = 4, row 6 = 5 levels (135 levels in total);
   configurable. Unlocks belong to the backpack (they move with the item).
3. **Designs instead of tiers:** Leather, Bamboo, Turtle Shell, Diamond and Netherite are looks of the same backpack.
   Designs are unlocked per player and chosen in a "Customise backpack" screen (player preview, list, progress bar
   for locked designs). Unlock conditions: Leather – craft a backpack; Bamboo – feed 10 different pandas with bamboo (owner decision 2026-12-09, was: collect 64 bamboo); Turtle Shell –
   craft a turtle shell; Diamond – mine 30 diamond ore; Netherite – own a netherite ingot. Only leather is crafted
   (recipe unchanged); the smithing upgrades are removed.
   **Designs from Backpacked (owner decision 2026-12-09, package D1):** twelve models from the Backpacked mod
   (MrCrayfish; rights handled by the owner) – Vintage, Cardboard Box, Sheep Plush, Honey Jar, Trash Can, Mini Chest,
   Wandering Bag, Piglin Pack, Rocket, End Crystal, plus the Bamboo Basket and Turtle Shell models, which replace the
   look of our Bamboo and Turtle Shell designs (their conditions stay). Models are turned to our layout, scaled
   ×1.25 to the size of the leather backpack and moved so their back lies flush on the player's back (nothing reaches
   into the player) and centred at the height of the back, so resizing never moves them up or down (owner
   2026-12-09); the sheep is 20 % smaller. Worn, the End Crystal is animated like in Backpacked (crystal bobs, the
   tilted frame spins; Trinkets render element `true_backpacks:spinning_crystal`); items and placed blocks show it
   still. Unlocking a design shows a toast like a vanilla advancement ("Backpack unlocked!" with the design's icon). Conditions as in
   Backpacked: Cardboard Box – chop 100 logs; Sheep Plush – shear a sheep 10 times; Honey Jar – honey bottle from a
   beehive or nest; Trash Can – bone meal from a composter 10 times; Mini Chest – open an unopened buried treasure
   chest; Wandering Bag – trade with a wandering trader; Piglin Pack – barter 5 times by handing a piglin a gold ingot;
   Rocket – fly 1000 blocks with elytra; End Crystal – kill the Ender Dragon. Leather stays the starting design
   (owner), so Vintage needs a condition of its own: unlock all 54 slots of a backpack (EIGENER VORSCHLAG, accepted by the
   owner 2026-12-10). Leather, Diamond and Netherite stay. "Customise backpack" shows all 15 as a 5 x 3 icon grid.
   More designs can follow in later updates; each new one needs its own owner decision.
4. **Every backpack survives fire and lava** (replaces "netherite is fireproof").
5. **Backpack screen** – vanilla-friendly, only lightly adapted (vanilla container look): title with the backpack
   name and a pencil button to **rename** it (free); a **sort** button (merge stacks, order items); a button for
   "Customise backpack"; locked slots show a lock and, on hover, the cost and "Hold to unlock".
6. **Augments – fixed, not selectable:** three bays on the left side of the backpack screen, each unlocked once for
   **30 levels**: bay 1 **Magnet**, bay 2 **Tool belt**, bay 3 **Quiver**. After unlocking, each can be switched on
   and off separately – nothing more. Augments work while the backpack is worn.
   - Magnet: items within 6 blocks fly to the player and go into the backpack (inventory when full); no filter.
   - Tool belt: when the player starts mining a block, the best matching tool from the backpack moves into the
     hand (swapped with the held item).
   - Quiver: bows and crossbows use ammunition from the backpack (B6); without it they don't. Pick block and the
     recipe book (B6) stay always active.
7. Everything else stays: pickup into the backpack, contents tooltip (B7, shows the unlocked slots), True HUD module
   (used/unlocked), True HUD ammo source (only with Quiver on), Trinkets back slot, hoppers (unlocked slots only),
   no backpack in a backpack, drop with contents on death.
8. Packages: **R1** remove the side panel, one backpack with designs as looks, new screen with locked slots and XP
   unlock · **R2** rename and sort · **R3** augments · **R4** designs and "Customise backpack" · **R5** polish,
   tests, benchmark, version.


## 13. Modules rework – owner decisions 2026-12-10 (supersedes the augments of section 12)
References (public information): Tool Belt by gigaherz (radial menu, any non-stackable item, first two slots shown
on the player), Archery Things (quiver with several arrow types, selected type is shot automatically, hotkey menu),
Quivers (worn in its own Trinkets slot, bows draw from it first), Simple Quiver (renders arrows by fill level).

1. **Bays hold module items.** The three bays (Magnet, Quiver, Tool belt) are still unlocked with 30 levels each, but
   unlocking only opens the bay. The function comes from the item placed in it: Magnet – True Accessories' Universal
   Attractor; Quiver – the Quiver item; Tool belt – the Tool Belt item. No on/off switch any more: clicking a bay
   opens the module's inventory; a button next to it takes the module out (with its contents; to the cursor, dropped
   if the inventory is full). Already unlocked bays of existing backpacks stay unlocked.
2. **Quiver** (item of True Backpacks): 3 x 3 inventory for arrows only (tag `#arrows`). Right-click in the hand opens
   it; worn alone in the back slot (instead of a backpack) or installed in the backpack. Ammunition order: off hand
   (vanilla), selected quiver slot, other quiver slots, inventory. Backpack contents are no longer ammunition.
   Quiver wheel (hotkey, default C, configurable) selects the arrow type. Rendered on the back with the current
   arrows and their fill level (like Simple Quiver).
3. **Tool Belt** (item of True Backpacks): 3 x 3 inventory for non-stackable items. Right-click in the hand opens it;
   worn in the belt slot (`legs/belt`, shared with True Accessories' belts – one or the other) or installed in the
   backpack. Tool wheel (same hotkey) swaps the held item with a belt slot. The first two slots are shown, scaled
   down: on the belt when worn, left and right on the backpack when installed (positions per design from the model
   bounds).
4. **Wheels** (design owner-approved 2026-12-11, like "Screw it! Too many keybinds"): nine ring segments with small gaps,
   green for the pointed one, gold rim for the chosen arrow type, the pointed item in the centre (no count), its name
   below, counts small at the icons, Minecraft font without shadow. The quiver wheel groups stacks of one arrow type
   into one segment with the total; segments without room left in the quiver are greyed; bows take the chosen type
   first. Holding the hotkey opens the last used wheel; scrolling while it is held switches between quiver and
   tool wheel (the scroll does not move the hotbar meanwhile). Only wheels whose module is worn or installed appear.
   The default key C overlaps vanilla's "save toolbar" in creative mode; it stays C and can be changed (owner).
5. **Visibility:** an eye button per module shows or hides its displayed items **for all players** (stored on the
   module item, so every client sees the owner's choice).
6. **Magnet:** the Universal Magnet in the magnet bay pulls items within 5 blocks (as worn) and the pickup puts them
   into the backpack first. Without True Accessories the magnet bay is greyed out with "requires True Accessories";
   True Backpacks has no compile dependency on it (checks the item id). The Attractor's tooltip gets a line
   "also fits the backpack's magnet bay" from True Backpacks (tooltip event, no change in True Accessories).
7. **Removed:** on/off bits and lamps, "On/Off/Click to switch" texts, the tool-belt auto swap when mining, ammunition
   from the whole backpack, the backpack's own item-less magnet. Texts and tooltips rewritten (EN/DE).
8. **Models:** belt and quiver models come from existing mods (owner: nothing self-made), only recoloured or lightly
   adapted; the quiver follows our quiver icon (traced vanilla quiver). Candidates are shown to the owner first. Chosen
   (2026-12-11): quiver from Simple Quiver (Strubbelkopp, MIT), recoloured, 2 px higher, 0–3 arrows by fill level;
   belt from gigaherz's Tool Belt (BSD-3), first two tools at the hips. **Quiver and tool belt are only visible when worn
   without a backpack**; an installed tool belt shows only its first two tools left and right of the backpack, an
   installed quiver shows nothing (owner 2026-12-11). Placed backpacks show the installed tool belt's first two tools too.
9. Crafting recipes (owner 2026-12-11, as in the reference mods): Quiver `LSL/LSL/LLL` (leather, string – Simple Quiver); Tool Belt `SLS/L L/LIL` (string, leather, iron ingot – gigaherz's Tool Belt).
11. **Handling (owner feedback 2026-12-10):** modules go in and out of the bays by drag and drop (shift-click works
    too); an open button beside the quiver and tool belt bays opens their inventory (none for the magnet); a module
    screen opened from a bay has a back arrow to the backpack, like "Customise backpack". Quiver and tool belt fill
    like a bundle: drag the module onto items or the items onto the module (also onto a module installed in a bay);
    right-click takes the last stack out. Their tooltip looks like the bundle's (items, or "Empty" with a description,
    and the fill bar). Sneak + right-click puts the quiver on the back. Picked-up arrows (also shot ones) of a type the quiver already holds go into
    the quiver first, before backpack and inventory, without a magnet (owner 2026-12-11). The installed magnet keeps an on/off lamp beside its bay (owner
    2026-12-11, component `true_backpacks:modules_off`), so it can stay installed while off.
10. Packages: **M1** bays take modules (drag and drop since 2026-12-10), magnet via Universal Magnet, old code removed · **M2**
    Quiver item, inventory, back slot, ammunition order, quiver wheel, True HUD ammo source · **M3** Tool Belt item,
    inventory, belt slot, tool wheel · **M4** rendering (quiver on the back with arrows and fill level, belt with two
    tools, tools at the backpack's sides, eye button) – after the owner chose the models · **M5** polish, tooltips,
    tests, benchmark, version 0.6.0.
