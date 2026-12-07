# True Backpacks – status

_Owned by the True Backpacks chat. Only that chat edits this file (see `docs/status/README.md`)._

**Current:** True Backpacks 0.2.0 – 0.3.0 – B1–B6 owner-checked; B7 (contents tooltip, "Slot: Back", panel/sidebar exclusion with True Accessories) done 2026-12-07, owner check pending. Not released (owner decision: everything goes public together). Credits: EnderPack model by Lupin (with permission), Trinkets Updated (MIT, bundled).

## Requests to other chats
- **To True Accessories (2026-12-07), answer to the sidebar request:** done on the backpack side – opening the
  accessory sidebar folds the backpack panel in. For the other direction please add a public static
  `AccessorySidebar.close()` (no arguments); True Backpacks calls it by name when its panel button is pressed (until then
  the backpack panel simply gives way). True Backpacks offers `net.mavenmc.backpacks.client.BackpackPanelClient.isOpen()`
  and `close()` if you prefer to close the panel from your side.

## History
- 2026-12-05: chat started (owner); reference licences checked (Inmis MIT, Traveler's Backpack LGPL-3.0,
  Sophisticated Backpacks ARR); spec draft written.
- 2026-12-05: owner approved the spec (tiers Leather/Bamboo/Turtle Shell/Diamond/Netherite, no abilities, Trinkets back slot, place/equip rules, own test models).
- 2026-12-05: B1 done – five tiers, crafting + smithing upgrades (contents kept), open in hand (vanilla chest screen, open backpack locked, no backpack in a backpack), own test models (compact for all tiers, previews vintage and trekking; generator `tools/backpacks/gen_models.py`).
- 2026-12-05: owner check of B1 OK (functions); trekking model dropped (owner). Compact model v2 (own, more detailed design). Owner asked for a 1:1 copy of the EnderPack model – not possible (All Rights Reserved); only with the author's written permission.
- 2026-12-05: Lupin gave written permission for the EnderPack model (kept privately by the owner); model integrated and recoloured per tier (`tools/backpacks/recolor_enderpack.py`), own test models removed.
- 2026-12-05: B3 – Trinkets Updated 4.2.1+26.3 bundled (ADR-0018), slot chest/back for players, sneak + right-click (air or block) puts the backpack on / swaps, key B opens the worn one, data-driven worn render (placement checked with CI screenshots). Tier looks per owner: leather recolour, bamboo = vanilla bamboo block, turtle = own scute plates, diamond = leather with diamond fittings, netherite = recolour + netherite fittings.
- 2026-12-05: owner feedback – diamond now fully vanilla diamond block, darkened with a constant item tint; turtle shell uses the shell of the vanilla turtle texture (single sprite added to the block atlas). Own scute texture removed.
- 2026-12-05: B2 – right-click on a block places the backpack like a chest (front towards the player), right-click opens it, sneak + right-click with an empty hand takes it back into the hand, mining with anything puts it into the inventory, other removal drops it with contents; hoppers work but never move a backpack; placed diamond backpack uses the same darkening tint.
- 2026-12-05: owner – pockets lighter and dark edges like EnderPack: recolour tiers get brighter pocket areas; bamboo, turtle shell and diamond get 1-px dark edge strips and a body/pocket tint pair (item + block).
- 2026-12-06: owner – leather and netherite approved; the edge strips on bamboo/turtle/diamond were in the wrong places, replaced by a cut-out outline overlay taken from the EnderPack texture's two darkest tones (same outline layout as leather/netherite).
- 2026-12-06: B4 – side panel left of the survival inventory with the worn backpack's slots (6 columns), fold button, recipe book and panel close each other, shift-click from the panel into the inventory; picked-up items go into a matching backpack stack first and into free backpack slots when the inventory is full. Mixins: InventoryMenu (panel slots), ItemEntity (pickup), slot-id fix after Trinkets rebuilds its slots, recipe-book screen (no item drop on panel clicks).
- 2026-12-06: B5 – True HUD module `true_backpacks:backpack` (icon + used/total slots, right of the hotbar, optional), icon in the True ModMenu frame (`tools/backpacks/make_icon.py`), benchmark `docs/benchmarks/2026-12-06-true-backpacks.md`, CHANGELOG 0.1.0.
- 2026-12-06: owner check of B5 OK (icon, credits, HUD module, editor). True Backpacks 0.1.0 finished.
- 2026-12-06: owner request B6 – the worn backpack counts as inventory extension: bow/crossbow ammunition, pick block into the hotbar, recipe book counts and uses its items (spec section 10). Version 0.2.0.
- 2026-12-06: worn backpack registered as ammo source for the True HUD Ammo HUD (`registerAmmoSource`, breaks true_hud <0.2.0).
- 2026-12-07: owner check of B6 OK (ammunition, ammo HUD, pick block, recipe book). True Backpacks 0.2.0 finished.
- 2026-12-07: B7 – contents tooltip as slot grid, "Slot: Back" line, backpack panel and True Accessories sidebar exclude each other. Version 0.3.0.
