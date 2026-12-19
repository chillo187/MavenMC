# True Backpacks – CurseForge page

Follows `docs/curseforge/TEMPLATE.md`. Release: **0.6.0** (Beta). Paste only the contents of the blocks.

## Mod Name
```text
True Backpacks
```

## Short Description
```text
A backpack that grows with you: up to 54 slots, 15 designs, and bays for a quiver, a tool belt and a magnet.
```

## Full Description
Paste with the editor set to Markdown:
```markdown
True Backpacks adds one backpack that grows with you: it starts with 9 slots and unlocks up to 54 with experience levels. Carry it, place it like a chest or wear it on your back, give it one of 15 designs, and extend it with a quiver, a tool belt and a magnet.

### Features
#### Backpack with up to 54 Slots
Nine slots are open from the start; hold the mouse button on the next locked slot to unlock it with experience levels (1 level per slot in the second row, up to 5 levels in the last row).

#### Open It Anywhere
Open the worn backpack with the B key, right-click it in your hand, or right-click a placed backpack.

#### Wear It on Your Back
The backpack has its own back slot and is shown on your character.

#### Place It Like a Chest
Place the backpack on the ground with all its contents, pick it up again, and never lose it to fire or lava.

#### Rename and Sort
Give your backpack a name of up to 20 characters for free and sort its contents with one click; a named backpack on the ground shows its name tag when you look at it.

#### 15 Designs
Leather, Vintage, Cardboard Box, Bamboo, Sheep Plush, Honey Jar, Trash Can, Turtle Shell, Mini Chest, Wandering Bag, Piglin Pack, Rocket, End Crystal, Diamond and Netherite change only the look, never the slots, and are chosen in "Customise backpack".

#### Design Challenges
Each design is unlocked once per player through its own challenge, such as chopping 100 logs, feeding 10 different pandas or flying 1000 blocks with an elytra; progress is shown on every locked design, a toast announces each new one, and creative mode has all designs.

#### Animated End Crystal
The End Crystal backpack bobs and spins on your back.

#### Contents Tooltip
Hovering a backpack shows its contents as a slot grid.

#### Smart Pickup
Picked-up items that already have a stack in the worn backpack go there first, and when your inventory is full, free backpack slots take everything else.

#### Inventory Extension
Pick block takes blocks out of the worn backpack, and the recipe book counts and uses its items, always after your inventory.

#### Module Bays
Three bays, each unlocked for 30 levels, take a quiver, a tool belt and a magnet by drag and drop; quiver and tool belt open with a button beside their bay.

#### Quiver
Holds 9 stacks of arrows, worn on your back or installed in the backpack; bows and crossbows use arrows in your hands first, then the arrow type you chose, then the rest of the quiver, then your inventory.

#### Arrows Go Home
Picked-up arrows, including your own shot arrows, go straight into the quiver when it already holds that arrow type.

#### Tool Belt
Holds 9 tools, worn in the belt slot or installed in the backpack.

#### Quiver and Tool Wheel
Hold C, point at a segment and let go to choose an arrow type or swap the tool in your hand; scrolling switches between the wheels, arrow types are grouped with their totals, and greyed segments show when the quiver is full.

#### Fill Like a Bundle
Drag the quiver or tool belt onto items or the items onto them – also onto a module installed in the backpack – and right-click to take the last stack out; their tooltips show the contents like a bundle.

#### Magnet Bay
A Universal Magnet in its bay pulls items within 5 blocks into the backpack and can be switched on and off without taking it out.

#### Visible Gear
The quiver shows up to three arrows by its fill level, the tool belt shows its first two tools at your hips, and an installed tool belt shows them at the sides of the backpack, also when it is placed; an eye button hides these tools and arrows for everyone.

### Compatibility
- **True Accessories** – the magnet bay takes its Universal Magnet (without True Accessories the bay stays greyed out); the Tool Belt uses the same belt slot as its belts, so you wear one or the other. Tested together.
- **True HUD** – shows how full the worn backpack is and counts the arrows in the quiver in its Ammo HUD. Tested together.
- **True Essentials** – its sort key, auto refill and new-item stars also work with the worn backpack. Tested together.
- **Sodium and Iris** – the game starts and runs with Sodium and Iris and with an active shader pack (automated release check).
- Other backpack, inventory or accessory mods are untested.

### Requirements
- **[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api)** – required on client and server.
- **Trinkets Updated** – already included in the mod file; no separate download.
- **True Core** – already included in the mod file; no separate download.
```

## Get the file from GitHub
1. Open https://github.com/chillo187/MavenMC/actions/workflows/release-check.yml (signed in).
2. Click **Run workflow**, keep branch `main`, enter the mod name (`backpacks`; several separated by spaces) and click
   **Run workflow**.
3. Wait for the green check mark (about 10 minutes), then click the run.
4. At the bottom under **Artifacts**, download **release-jars**, unzip it and upload `true_backpacks-<version>+mc26.3.jar`.

Never upload a jar from your own build folder – only this file passed the release check.

## Upload form (not part of the page text)
| Field | Value |
|---|---|
| File | `true_backpacks-0.6.0+mc26.3.jar` – workflow "Release check", artifact `release-jars` (run and SHA-256: see below) |
| Logo | `true_backpacks_logo.png` (400 × 400) |
| Class / main category | Mods / Storage (also: Armor, Tools and Weapons) |
| License | All Rights Reserved |
| Release type | Beta |
| Game version, loader, Java | 26.3, Fabric, Java 25 |
| Environment | Client and Server (needed on both) |
| Relations | Fabric API – required dependency |

Credits in the mod file (shown in True ModMenu): Lupin (backpack model, EnderPack), MrCrayfish (design models,
Backpacked), Strubbelkopp (quiver model, Simple Quiver, MIT), gigaherz (tool belt model and icon, Tool Belt,
BSD-3-Clause).

## File changelog (0.6.0)
```markdown
- First public file.
- Backpack with up to 54 slots (9 open, the rest unlocked with experience levels); carry it, place it like a chest or wear it on your back; open with B.
- 15 designs with their own unlock challenges, chosen in "Customise backpack".
- Three module bays (30 levels each): Quiver, Tool Belt and the Universal Magnet from True Accessories, put in by drag and drop.
- Quiver and tool wheel on C; quiver and tool belt fill like a bundle and are shown on your character.
- Rename, sort, contents tooltip, smart pickup, pick block and recipe book from the worn backpack.
- Requires Fabric API; Trinkets Updated and True Core are included.
```
