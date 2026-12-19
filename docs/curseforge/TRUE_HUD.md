# True HUD – CurseForge page

Follows `docs/curseforge/TEMPLATE.md`. Release: **0.2.0** (Beta). Paste only the contents of the blocks.

## Mod Name
```text
True HUD
```

## Short Description
```text
A freely arrangeable HUD with armor, effects, an inspector for what you look at and a list of everything you pick up.
```

## Full Description
Paste with the editor set to Markdown:
```markdown
True HUD adds clear, compact displays for armor, durability, arrows, effects and your inventory, which you can move, resize and switch off with the mouse. An inspector shows what you are looking at, and a pick-up list shows everything you collect. It runs on the client and works on every server; installed on the server as well, it also shows container contents, creature details and exact pick-up amounts.

### Features
#### HUD Editor
Move every display with the mouse, snap it to a grid or place it freely with Shift, resize it with the mouse wheel, hide it with the eye button and reset it with a right click; open the editor from the settings or with `/truehud edit`.

#### HUD Size
Scale all displays together, and each display on its own in the editor.

#### Armor HUD
Main hand, helmet, chestplate and quiver sit left of the hotbar, off hand, leggings and boots right of it, each with its durability; empty slots show the familiar outline, and one column instead is available.

#### Durability Display and Warning
Show durability in percent, in points or as a bar only, and let items blink red below a warning level you choose.

#### Arrow Count
The quiver slot shows how many arrows you carry, including spectral and tipped arrows.

#### Totem Count
While you hold a totem in your off hand, its slot shows how many totems you carry in total.

#### Potion HUD
Active effects with level and remaining time in four styles: icon and time, icon with name and time, framed with level, or tiles with a small bar in the effect's colour; effects about to end blink, and the default effect icons can be hidden.

#### Inventory HUD
Shows the 27 main inventory slots, wide or tall and optionally compact; it is off by default and hidden while an inventory is open.

#### Inspector
Shows the block, fluid or creature you look at with icon, name and the mod it comes from, plus health and armor of creatures; it moves below boss bars.

#### Inspector Details
See breaking progress, whether your tool can harvest the block, crop growth, redstone power, repeater delay, comparator mode, note block tone, honey level, jukebox and lectern contents, books in a chiseled bookshelf, bookshelves around an enchanting table, babies, villager professions and animal armor.

#### Container Contents and Creature Details
With True HUD on the server, the inspector shows the contents of chests and other containers – never of loot chests that were not opened yet – plus active effects, the owner of tamed animals and timers such as growing up, breeding cooldown, next egg, next armadillo scute and zombie villager cure time.

#### Pick-up Notifier
Lists the items, experience and arrows you pick up in the bottom right corner, combines pick-ups of the same item and lets each entry slide out after a few seconds.

#### Pick-up Notifier Options
Choose icon, name, amount style, rarity colour, inventory total, background, display time and how entries are combined; entries can pulse when they get more, many different items at once become one "Various items" entry, and large amounts can be shortened to 1K or 1.5M.

#### Hidden Items
Hide single items, whole item tags or all items of a mod from the pick-up list, hide common items, or turn the list off in creative mode.

#### Exact Partial Pick-ups
With True HUD on the server, items picked up from a stack that only partly fit into a full inventory are listed with the exact amount.

#### Displays from Other Mods
Other mods can add their own displays, arrow sources and inspector lines, which you arrange in the same editor.

#### Languages
All texts are available in English and German.

#### Lightweight
All displays together take about 0.08 ms per frame, the default displays about 0.04 ms (measured in our automated tests).

### Compatibility
- **True ModMenu** – confirmed: True HUD's settings open in True ModMenu's settings screen. Without it, the editor is still available with `/truehud edit`.
- **True Backpacks** – confirmed: its backpack display can be placed in the HUD editor. Its quiver adds its arrows to the arrow count (built-in integration, not tested separately).
- **Sodium and Iris** – confirmed in a test run, also with an active shader pack.
- **Servers** – works on every server, including vanilla servers. Container contents, creature details and exact partial pick-ups need True HUD on the server too; the server part is checked in automated tests on a dedicated server.
- **Blocks and creatures of other mods** – the inspector shows their name and mod; extra details appear only for mods that add them. Other mods are not tested individually.
- **Forge and NeoForge** – not available; True HUD is made for Fabric only.

### Requirements
- **[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api)** – for Minecraft 26.3, on the client, and on the server if True HUD is installed there.
- **True Core** – already included in the mod file; no separate download.
```

## Get the file from GitHub
1. Open https://github.com/chillo187/MavenMC/actions/workflows/release-check.yml (signed in).
2. Click **Run workflow**, keep branch `main`, enter the mod name (`hud`; several separated by spaces) and click
   **Run workflow**.
3. Wait for the green check mark (about 10 minutes), then click the run.
4. At the bottom under **Artifacts**, download **release-jars**, unzip it and upload `true_hud-<version>+mc26.3.jar`.

Never upload a jar from your own build folder – only this file passed the release check.

## Upload form (not part of the page text)
| Field | Value |
|---|---|
| File | `true_hud-0.2.0+mc26.3.jar` – workflow "Release check", artifact `release-jars` (run 50544109463: https://github.com/chillo187/MavenMC/actions/runs/50544109463), SHA-256 `2e1dd012248054751a6e4dbc15536bc58e927424d655b3bd5d406bf79369229a` |
| Logo | `true_hud_logo.png` (400 × 400) |
| Class / main category | Mods / Map and Information (also: Utility & QoL) |
| License | All Rights Reserved |
| Release type | Beta |
| Game version, loader, Java | 26.3, Fabric, Java 25 |
| Environment | Client and Server (server optional – only for container contents, creature details and exact partial pick-ups) |
| Relations | Fabric API – required dependency; True ModMenu – optional dependency (settings screen) |

## File changelog (0.2.0)
```markdown
- New Inspector: shows the block, fluid or creature you look at with name, mod, health, armor and many details such as breaking progress, harvest tool, growth and redstone.
- New Pick-up Notifier: lists picked-up items, experience and arrows in the bottom right corner, with many options and filters.
- Optional server part: container contents, creature effects, owner and timers, and exact amounts for partial pick-ups.
- Armor HUD redesigned beside the hotbar with quiver and arrow count, and vanilla outlines for empty slots.
- New Potion HUD style: tiles with a small bar for the remaining time.
- Other mods can add arrow sources and inspector lines.
- Includes True Core 0.4.0 (no separate download).
```
