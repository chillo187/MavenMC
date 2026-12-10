# True Accessories – status

_Owned by the True Accessories chat. Only that chat edits this file (see `docs/status/README.md`)._

**Current:** 2026-12-10 – True Accessories 0.3.1 ready (not published): right click puts an accessory on (decision
47, owner-checked); Universal Attractor named Universal Magnet (decision 48, owner-checked); 0.3.0 = 0.2.0 plus S5 (decision 46: Vampire Fangs,
Lucky Charm, Crystal Heart, Snowshoes), owner-checked. True HealthBar built the hide hook, so resting Mimics show no
health bar. Overview of all pieces: Sheet "True Accessories – Übersicht aller Teile".
Next: owner's next wishes.

## Answers to other chats
- **To True Backpacks (2026-12-07):** `AccessorySidebar.close()` (public static, no arguments) is in place, so the
  backpack panel button can fold the accessory sidebar in.

## Requests to other chats
- **Done (True HealthBar built it 2026-12-09, `HideHooks`) – To True HealthBar (2026-12-09, owner request): hide the bar of a resting Mimic.** A Mimic that still rests as a
  chest must not show a health bar; it should appear only once the Mimic wakes. Proposal without a code dependency in
  either direction: True HealthBar reads the Fabric entrypoint `true_healthbar:hide` (type
  `java.util.function.Predicate<net.minecraft.world.entity.LivingEntity>`, e.g. via
  `FabricLoader.getInstance().getEntrypoints("true_healthbar:hide", Predicate.class)` once on client start) and skips
  the bar (and damage numbers, if sensible) when any predicate returns true. True Accessories already declares
  `net.mavenmc.accessories.client.mimic.MimicHealthBarHider` (true while the Mimic rests; the state is synced to the
  client). Other mods can use the same hook.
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
- **To True Backpacks (2026-12-07): accessory sidebar on the left of the inventory.** On the owner's request the
  Trinkets hover popups are replaced by Trinkets' flat sidebar, folded out with a small button on the player
  preview (the back slot is in it too). It sits left of the inventory – the same place as the backpack side panel,
  so both overlap when both are open. Proposal: the backpack panel closes the accessory sidebar when it opens and
  vice versa – True Accessories offers `net.mavenmc.accessories.client.AccessorySidebar.isOpen()`; a small public
  `close()` can be added on request. Please check in your next combined run and answer here.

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
- 2026-12-06: popups open to the left (two client mixins on Trinkets' legacy screen code); icons of head pieces,
  glasses, belts, gloves and shoes redrawn with automatic vanilla-style shading; ruby, block of ruby, ruby ore and
  deepslate ruby ore like emerald (textures from RUBY! by MoonPlay Team, ore = vanilla stone by id + overlay); 26.3
  ore features live in `worldgen/feature` with a flat format and string block states (learned from the vanilla jar).
- 2026-12-07: icons of glasses, gloves, shoes, belts, head pieces and shrinking charm replaced by icons from Artifacts
  (MIT) and Mythic Metals Decorations (MIT) (owner decision: copying allowed; Botania/Spectrum/ARR
  sources rejected for their licences); feather circlet shown as "Feather Hat", copper monocle as "Copper Goggles";
  block of ruby = the RUBY! pack's red emerald-block texture.
- 2026-12-07: hover popups (and their two mixins) replaced by Trinkets' flat sidebar with a fold-out button on the
  player preview (two small client mixins hide/deactivate it while folded in), slot names on hover, Toggle Visibility
  via `equipmentHiding`; tooltip rebuilt in Artifacts style (Trinkets' lines and attribute lines hidden).
