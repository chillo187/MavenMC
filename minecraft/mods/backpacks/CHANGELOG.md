# Changelog – True Backpacks

## 0.5.0 – 2026-12-10 (not published) – designs
- Ten new designs with the models from Backpacked: Vintage, Cardboard Box, Sheep Plush, Honey Jar, Trash Can,
  Mini Chest, Wandering Bag, Piglin Pack, Rocket, End Crystal; Bamboo and Turtle Shell get the Bamboo Basket and
  Turtle Shell models. 15 designs in total, sized like the leather backpack and centred on the back.
- Unlock challenges as in Backpacked: chop 100 logs, shear a sheep 10 times, honey bottle from a beehive, bone meal
  from a composter 10 times, open an unopened buried treasure chest, trade with a wandering trader, barter 5 times with
  a piglin, fly 1000 blocks with elytra, kill the Ender Dragon; Vintage: unlock all 54 slots of a backpack.
- "Customise backpack" shows all designs as a 5 x 3 grid with progress for locked ones.
- The End Crystal backpack is animated on the back (bobbing crystal, spinning frame).
- Unlocking a design shows a "Backpack unlocked!" toast like a vanilla advancement.
- Performance check: `docs/benchmarks/2026-12-10-true-backpacks-0.5.0.md`.

## 0.4.0 – 2026-12-09 (not published) – rework 2.0
- One backpack with 54 slots: 9 open from the start, the others are unlocked one by one with XP levels
  (row 2 = 1, row 3 = 2, row 4 = 3, row 5 = 4, row 6 = 5 levels per slot) by holding the mouse button on the next
  locked slot. No side panel anymore: open with key B, right-click in the hand or right-click on a placed backpack.
- Designs instead of tiers: Leather, Bamboo, Turtle Shell, Diamond, Netherite – same slots, only the look changes,
  chosen in "Customise backpack". Unlocked per player: Leather – craft a backpack; Bamboo – feed 10 different pandas
  with bamboo; Turtle Shell – craft a turtle shell; Diamond – mine 30 diamond ore; Netherite – get a netherite ingot.
  Creative mode has all designs. Smithing upgrades removed.
- Every backpack survives fire and lava.
- Rename (free, up to 20 characters) and sort buttons; a named placed backpack shows its name tag while aimed at.
- Three fixed augments, 30 levels each, switchable after unlocking: Magnet (items within 6 blocks fly to you and go
  into the backpack first), Tool belt (the best tool from the backpack moves into your hand when you start mining),
  Quiver (bows and crossbows take ammunition from the backpack only with the Quiver on).
- New screen in vanilla greys with dashed outlines, padlock icons and a green hold-to-unlock fill.
- Performance check: `docs/benchmarks/2026-12-09-true-backpacks-0.4.0.md`.

## 0.3.0 – 2026-12-07 (not published)
- B7: hovering a backpack shows its contents as a slot grid (like Shulker Box Tooltip), plus "Slot: Back".
- The backpack side panel and the True Accessories sidebar no longer overlap: only one is open at a time.

## 0.2.0 – 2026-12-06 (not published)
- B6: the worn backpack works as an inventory extension – bows and crossbows take ammunition from it, pick block
  (middle mouse button) moves a block from it into the hotbar, the recipe book counts and uses its items.
  The inventory is always used first.
- The True HUD Ammo HUD also counts arrows and rockets in the worn backpack (needs True HUD 0.2.0).

## 0.1.0 – 2026-12-06 (ready, not published – owner decision: no public releases before all mods and the launcher are done)
- B1: five backpack tiers (Leather 18, Bamboo 27, Turtle Shell 36, Diamond 45, Netherite 54 slots), crafting and
  smithing upgrades that keep the contents, open with right-click in the hand, no backpack inside a backpack,
  EnderPack model by Lupin (with permission), tier looks.
- B2: place like a chest, open, sneak + right-click to take it back, mining returns it with contents, hoppers.
- B3: Trinkets back slot (bundled), sneak + right-click to wear, key B opens the worn backpack, render on the back.
- B4: side panel with the worn backpack left of the inventory (fold button), pickup into the worn backpack.
- B5: True HUD module (worn backpack with used/total slots, optional), mod icon, performance check
  (`docs/benchmarks/2026-12-06-true-backpacks.md`).
