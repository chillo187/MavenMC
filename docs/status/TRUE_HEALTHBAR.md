# True HealthBar – status

_Owned by the True HealthBar chat. Only that chat edits this file (see `docs/status/README.md`)._

**Current:** HB1, HB2, HB2b accepted 2026-12-08; HB2c (real damage in singleplayer, healing me/others,
type 15, redesigned H screen with three tabs) and the HB3 start (boss bars: size, height, health text, name) built;
HB3b (boss bar styles Barebones / Immortal / Nameless Guardian, boss head in the middle, spec 17) and HB3c (own
frames, spec 18) and HB3d (feedback: 9 own frames, head sockets, bar colours, spec 19) and HB3e (heart count for types 8/9, Barebones
colours, boss name colour, spec 20) built, waiting for the owner's
check.

## Requests to other chats
- (none)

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
