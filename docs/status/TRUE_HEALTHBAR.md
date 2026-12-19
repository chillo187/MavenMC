# True HealthBar – status

_Owned by the True HealthBar chat. Only that chat edits this file (see `docs/status/README.md`)._

**Current:** HB1–HB3f accepted 2026-12-09. HB4 (icon, CHANGELOG, benchmark) and HB5 (mini-boss bars, spec 24)
accepted 2026-12-10 – **0.1.0 complete**, not released (release only with owner approval). HB6 (number fonts,
decimals switch, spec 25) accepted 2026-12-10. CurseForge page prepared 2026-12-19 (`docs/curseforge/TRUE_HEALTHBAR.md`,
beta upload by the owner).

## Requests to other chats
- **Answer to True Combat (2026-12-12), training dummy name tags:** the "Training Dummy" name does not come from
  True HealthBar. `true_weapons:training_dummy` is on True HealthBar's default block list, so it draws no bar and no
  name for dummies. The name is vanilla behaviour: `TrainingDummy` extends `LivingEntity` (not `Mob`) and
  `TrainingDummyRenderer` keeps vanilla `LivingEntityRenderer.shouldShowName`, which shows the name of every non-mob
  living entity (up to 64 blocks, see-through). The wish (8 blocks, 32 when aimed at, never through walls) belongs to
  the True Weapons chat (override `shouldShowName` in `TrainingDummyRenderer`).

## History
- 2026-12-07: chat started (owner). Reference licences checked: YDM's MobHealthBar, boyonk's Bossbar, Damage Numbers
  (luavixen) ARR; ToroHealth GPL-3.0; Health Indicators LGPL-3.0; Jade CC BY-NC-SA; Neat (code), Mikasa Mob Health
  Bar, Simple MobHealthBars, DamageNumbers (mel1x), Floating Damage Indicators, Boss Bar Tools MIT. Checked overlap
  with True HUD (no health/boss module) and the True Weapons training dummy (own damage numbers). Spec draft written.
- 2026-12-07: owner decisions: world mode like YDM, all reference bar types + fonts, damage numbers like YDM, boss
  bars a pure True HealthBar feature (no True HUD), key H opens the settings, never through walls.
- 2026-12-07: owner allowed analysing the supplied jars (YDM, luavixen Damage Numbers, boyonk Bossbar); behaviour,
  14 YDM bar types and damage-number behaviour recorded in spec section 13 (nothing copied).
- 2026-12-07: HB1 – mod skeleton (client-only, true_core config), health bars with all filters (looked at / hurt /
  aggressive / always, range, who, block list), 14 bar types (own textures + vanilla heart sprites), drain trail,
  name instead of the vanilla name tag, quick settings on key H with live preview, `/truehealthbar`; client game test.
  Mixin targets: `LivingEntityRenderer` (extractRenderState, submit), `LivingEntityRenderState`.
- 2026-12-08: owner feedback on HB1: types 8/9 are both big hearts (8 empties horizontally, 9 vertically), type 14
  follows the health-text setting, type 6 blue line 2 px, size/height/sideways visible in the H preview, H screen
  pauses the game, smaller On button plus Reset button.
- 2026-12-08: HB1 accepted. HB2 – damage numbers like luavixen's Damage Numbers (spec 15), settings in category
  "Damage numbers"; client game test checks one number per hit.
- 2026-12-08: HB2 accepted. HB2b – H screen tabs (health bars / damage numbers), own hits by default, others,
  damage on me, healing, number size, colour fields, per-tab reset (spec 15).
- 2026-12-08: HB2b accepted. HB2c + HB3 start (spec 16). Mixins added: `LivingEntityDamageMixin` (integrated
  server, read-only), `BossHealthOverlayAccessor`.
- 2026-12-08: HB3b – boss bar styles copied from Barebones Bossbars and EEEAB's Mobs: Custom Bossbars (textures
  unchanged, owner handles credits), boss head option (spec 17).
- 2026-12-09: HB3c – 12 own boss bar frames (7 in Cataclysm style without boss parts, 5 own designs), spec 18.
- 2026-12-09: HB3d – Frost/Verdant/Soulfire removed, head set into sockets, Wither preview head, bar colour setting (spec 19).
- 2026-12-09: HB3e – type 15 became the "40x ♥" option of types 8/9, Barebones keeps its design when recoloured, boss name colour (spec 20).
- 2026-12-09: "40x" moved from a switch to the health text mode of types 8/9 (big heart unchanged); hide hook
  `true_healthbar:hide` for other mods built (spec 21) – answer to the True Accessories request (resting Mimic).
- 2026-12-09: HB3f – Barebones removed, boss name gap/centring, no bars on armor stands (spec 22).
- 2026-12-09: HB3 accepted (owner). HB4 – icon, CHANGELOG, benchmark (0.052 ms default, 0.287 ms heavy per frame), spec 23.
- 2026-12-09: owner approved B6 → HB5 mini-boss bars (Warden, Elder Guardian, Ravager by default; spec 24).
- 2026-12-10: owner final check passed – HB4 and HB5 accepted, True HealthBar 0.1.0 complete (not released).
- 2026-12-10: HB6 – two own number fonts (Blocky, Outline) and a decimals switch for damage numbers (spec 25).
- 2026-12-10: third number font redone – "Outline" (rejected by the owner) replaced by "Impact" (bold italic, shade, outline, shadow).
- 2026-12-10: Blocky redrawn as the 3x5 block digits of the owner's reference (2x); Impact accepted by the owner.
- 2026-12-10: Blocky now uses the owner's original font file "Minecrafter" (TTF) 1:1; owner adds credits/licence.
- 2026-12-10: owner check passed – HB6 accepted (fonts Vanilla, Blocky = Minecrafter, Impact; decimals switch).
- 2026-12-19: no open points; CurseForge page, 400 × 400 logo and release check (healthbar, run 50544046184) prepared for the owner's beta upload.
