# Changelog – True Essentials

Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), versions: SemVer + `+mc<minecraft>`.

## [0.1.0+mc26.3] – unreleased
### Added
- Armor stand inventory: right click on the base plate opens armor, main-hand and off-hand slots with a live preview
  and a button that switches the pose (server rule, can be switched off).
- Sort inventories and containers with one key (default R) or a button: equal stacks are merged, the order is that of the
  creative inventory, or name, item id or amount. With an open container the key sorts only the container.
- Buttons that move matching items or everything between the inventory and the open container.
- Instant with True Essentials on the server; works with normal clicks on servers without it (speed adjustable).
- Taking items out of a container fills the hotbar only when the inventory has no room.
- Hold Shift and drag with the left button to move every stack you pass over.
- Mouse wheel over a stack moves single items to the other inventory or fetches them (direction adjustable).
- Auto refill: when the last item in the hand is placed, eaten, thrown, dropped or a tool breaks, the next one comes from
  the inventory. Every case can be switched off; the rest of the hotbar is only used if wanted.
- Newly picked-up items get an animated star in the inventory and on the hotbar (gold, white, cyan, red or the color of the
  item name). It moves along with the item and disappears on hover or when the slot is selected. Items that go into the
  worn backpack of True Backpacks (full inventory, magnet module) get the star there.
- Shulker boxes from the inventory, like bundles: left click puts the held item in, right click takes a stack out, the
  mouse wheel chooses which one, Ctrl moves single items, dragging a held box over slots puts them all in. Contents as
  slots in the tooltip, a fill bar and a hint on boxes the held item fits into. Optionally the ender chest item too.
  Moving items needs True Essentials on the server; the preview works everywhere.
- Potions (also splash, lingering, water bottles) and stews stack to 16 (adjustable up to 64), with a one-second cooldown
  after throwing a splash or lingering potion. The server decides and tells the client; on servers without True
  Essentials nothing changes. The brewing stand still takes one potion per slot.
- Building: invisible item frames (Shift + right click with a glass pane; empty frames show up, everything else as in
  vanilla), free ladders (on a block or a ladder, or hanging under one),
  climbable upright chains, Shift + right click extends ladders and chains downwards, fences connect to walls, other
  fences, panes and bars.
- Gameplay: food values like AppleSkin (tooltip, saturation and exhaustion on the hunger bar, preview of hunger,
  saturation and health of held food, F3 line), armor up to 40; armor and hearts above 20 as more rows, one row with "2x"
  or an amber outline (each its own setting), loot beams on valuable dropped items (soft beam, ground glow, rising motes,
  item list, own settings screen, works with shader packs).
- Bookshelves: a bookshelf and a chiseled bookshelf for every wood (vanilla books, frame of the wood; recipes from its
  planks and slabs), enchanted books in chiseled bookshelves shimmer like enchanted items (also with shaders), the book
  under the crosshair is named. The vanilla recipes take oak only.
- Armor stands: new stands have arms; Shift + right click with an empty hand switches through the 13 Bedrock poses.
- The sort key also sorts renamed backpacks (True Backpacks).
- Auto refill takes the next stack from the worn backpack when the inventory has none (True Backpacks on the server).
- The hotbar is left out (can be changed). Every button can be switched off.
