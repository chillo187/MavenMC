# True Accessories – status

_Owned by the True Accessories chat. Only that chat edits this file (see `docs/status/README.md`)._

**Current:** A1 checked by the owner 2026-12-06; A2 done (CI green), waiting for the owner's check. A2b (feet slot +
5 items from the Artifacts analysis) done. Open: ruby + ruby ore, stamina jewellery (proposal in chat). Next: A3.

## Requests to other chats
- **To True Combat (2026-12-06, owner decision Q24): stamina as attributes.** True Accessories wants jewellery with a
  stamina bonus (later: ruby ring/necklace). Today the stamina maximum and regeneration only come from the config
  (`CombatConfig.maxStamina`, `staminaRegen`), so other mods cannot raise them. Request – same pattern as
  `DodgeAttributes`:
  1. Register two syncable player attributes, holding only the bonus on top of the config value:
     `true_combat:max_stamina` (extra stamina points, 0–100) and `true_combat:stamina_regen` (extra regeneration as a
     fraction, +0.1 = +10 %, 0–5).
  2. `StaminaServer` uses `config.maxStamina() + attribute` and `config.staminaRegen() / 100 × (1 + attribute)`; the
     stamina bar / HUD shows the new maximum; the current stamina is clamped when the maximum drops (item taken off).
  3. Attribute names translated (en/de), so the item tooltips read "+2 Max Stamina".
  True Accessories references the attributes only by id and only when `true_combat` is loaded (optional
  integration, no code dependency). Please reply in this file or in `docs/status/TRUE_COMBAT.md` with the final ids.

## History
- 2026-12-06: chat started (owner); reference licences checked (Trinkets Updated MIT, Trinkets MIT, Accessories by
  Wisp Forest MIT – ADR-0018's "custom licence" note is outdated, Curios LGPL-3.0-or-later/NeoForge only, Artifacts
  MIT code with unclear asset licence); spec draft written.
- 2026-12-06: owner decisions Q1–Q11: slots head/glasses/necklace/elytra/2 rings/belt/gloves, chest loot only,
  identical rings stack, unbreakable, not enchantable, visibility settings, All-Rights-Reserved; follow-up
  questions Q12–Q16 added to the spec.
- 2026-12-06: owner approved the spec (Q12–Q16: elytra slot visible, one glove slot, glasses/belt/glove items as
  proposed, loot as proposed). A1 started.
- 2026-12-06: A1 – mod skeleton (`minecraft/mods/accessories`), Trinkets slots head/hat, head/face, chest/necklace,
  chest/cape (vanilla elytra, glides from the slot, rendered on the back), hand/ring, offhand/ring, hand/glove,
  legs/belt; one accessory per kind (diamond ring, golden heart necklace, golden circlet, diving goggles, leather belt,
  leather gloves) with bonuses via the Trinkets attribute modifier component (entry marked unique = per-slot id, so
  identical rings stack); unbreakable, not enchantable; own textures (`tools/accessories/gen_textures.py`); server and
  client game tests (popups checked via log screenshots). Popups: head group at the helmet, chest group (elytra,
  necklace, back) at the chestplate, belt at the leggings, off-hand ring at the offhand; the hand group (glove, main-hand
  ring) is its own slot beside the player preview (Trinkets default for groups without a vanilla slot). Added to the
  combined True ModMenu run and to the CI client game tests (`.github/workflows/build.yml`, own lines only).
- 2026-12-06: owner checked A1 ("passt erstmal"). A2 – all 23 approved accessories (5 rings, 5 necklaces, 3 head
  pieces, 3 glasses, 4 belts, 3 gloves) with textures (shared templates + material palettes in
  `tools/accessories/gen_textures.py`) and bonuses (several per item possible; percentages as ADD_MULTIPLIED_BASE).
  Trinkets shows slot and bonuses in the tooltip ("When equipped: …", checked via log screenshot). Game test checks
  every bonus while worn and after taking it off.
- 2026-12-06: Artifacts (MIT) and Jewelry (RPG Series, ARR – ideas only) analysed; owner decisions Q17–Q19. A2b –
  feet slot `feet/shoes` and rabbit-foot shoes, flippers, running shoes, steadfast spikes, shrinking charm (28 items).
- 2026-12-06: owner feedback: hover popups covered by the slot tooltip, non-ring/necklace icons need a rework;
  decisions Q21–Q24 (ruby like emerald, no recipes yet, stamina request to True Combat).
