# True Essentials – CurseForge page

Follows `docs/curseforge/TEMPLATE.md`. Release: **0.1.0** (Beta). Paste only the contents of the blocks.

## Mod Name
```text
True Essentials
```

## Short Description
```text
Vanilla-friendly quality of life for inventories, building and survival: sorting, auto refill, easy shulker boxes, food values, loot beams and more.
```

## Full Description
Paste with the editor set to Markdown:
```markdown
True Essentials collects the small improvements you miss every day in Minecraft and keeps them close to the vanilla look and feel. It covers inventory handling, building helpers and survival information in one mod. Every function can be switched off on its own, and features that change the world are decided by the server.

### Features
#### Inventory Sorting
Press `R` or click a button to sort your inventory or the open container; equal stacks are merged and the order follows the creative inventory, or name, item ID or amount.

#### Quick Transfer
Buttons move all matching items or everything between your inventory and the open container; the hotbar is left out by default.

#### Mouse Functions
Hold Shift and drag with the left mouse button to move every stack you pass over, or use the mouse wheel over a stack to move single items between inventories.

#### Auto Refill
When the last item in your hand is placed, eaten, thrown or dropped, or a tool breaks, the next matching stack moves into your hand; every case can be switched off.

#### New Item Highlight
Freshly picked-up items get a small animated star in the inventory and on the hotbar until you hover over them or select the slot; five colors to choose from.

#### Easy Shulker Boxes
Put items into a shulker box or take them out right from the inventory, like a bundle, and see its contents and fill level in the tooltip; the ender chest can be added as an option.

#### Stackable Potions and Stews
Potions, splash and lingering potions, water bottles and stews stack to 16 (adjustable up to 64), with a short cooldown after throwing a splash or lingering potion.

#### Invisible Item Frames
Shift + right-click an item frame with a glass pane to make it invisible, so only the item inside is shown.

#### Free Ladders and Climbable Chains
Place ladders without a wall behind them, climb upright chains, and Shift + right-click to extend ladders and chains downwards.

#### Connected Fences and Walls
Fences connect to walls, other fences, glass panes and iron bars.

#### Armor Stands
New armor stands have arms, Shift + right-click with an empty hand switches through 13 poses, and a right-click on the base plate opens an inventory with armor and hand slots, a live preview and a pose button.

#### Bookshelves for Every Wood
Bookshelves and chiseled bookshelves for every wood type, crafted from that wood's planks and slabs; enchanted books in chiseled bookshelves shimmer, and the book you look at is named.

#### Food Values
Food tooltips show hunger and saturation, the hunger bar shows saturation and exhaustion, and holding food previews how much hunger, saturation and health it restores.

#### Armor and Health Display
Armor can go up to 40 points, and armor or hearts above 20 are shown as extra rows, as one row with "2x" or with an amber outline, each chosen separately.

#### Loot Beams
Valuable dropped items get a soft colored beam, a ground glow and rising particles, with their own settings screen, an editable item list and automatic shader pack detection; the drop sound is off by default.

### Compatibility
- **True ModMenu** – confirmed: install it to change all settings in-game.
- **True Backpacks** – confirmed: the sort key sorts backpacks, auto refill can take items from the worn backpack, and new items in the backpack are highlighted.
- **Sodium and Iris** – confirmed in a test run, also with an active shader pack.
- **Servers** – install True Essentials on the server and on the client for all features. Sorting and transfer buttons fall back to normal clicks on servers without the mod; shulker box handling, stack sizes, building features and the armor stand inventory then stay off. Playing on public servers without the mod has not been tested yet.
- **Forge and NeoForge** – not available; True Essentials is made for Fabric only.

### Requirements
- **[Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api)** – required on the client and the server.
- **True Core** – already included in the mod file; no separate download.
```

## Get the file from GitHub
1. Open https://github.com/chillo187/MavenMC/actions/workflows/release-check.yml (signed in).
2. Click **Run workflow**, keep branch `main`, enter the mod name (`essentials`; several separated by spaces) and click
   **Run workflow**.
3. Wait for the green check mark (about 10 minutes), then click the run.
4. At the bottom under **Artifacts**, download **release-jars**, unzip it and upload `true_essentials-<version>+mc26.3.jar`.

Never upload a jar from your own build folder – only this file passed the release check.

## Upload form (not part of the page text)
| Field | Value |
|---|---|
| File | `true_essentials-0.1.0+mc26.3.jar` – workflow "Release check", artifact `release-jars` (run 50547910578: https://github.com/chillo187/MavenMC/actions/runs/50547910578), SHA-256 `92202c9f5629c0369cf11884c4476fd748c3f4fa07fc238777dbf336bd25c34f` |
| Logo | `true_essentials_logo.png` (400 × 400) |
| Class / main category | Mods / Utility & QoL (also: Storage, Map and Information) |
| License | All Rights Reserved |
| Release type | Beta |
| Game version, loader, Java | 26.3, Fabric, Java 25 |
| Environment | Client and Server |
| Relations | Fabric API – required dependency; True ModMenu – optional dependency; True Backpacks – optional dependency |

## File changelog (0.1.0)
```markdown
- First beta release.
- Inventory: sorting, quick transfer, mouse functions, auto refill, new item highlight, easy shulker boxes, stackable potions and stews.
- Building: invisible item frames, free ladders, climbable chains, connected fences and walls, armor stands with arms, poses and an inventory, bookshelves for every wood.
- Survival: food values, armor up to 40 with three display styles for armor and hearts, loot beams.
```
