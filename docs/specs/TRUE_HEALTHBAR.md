# True HealthBar – specification (draft)

_Status: draft 2026-12-07; owner answers in section 11, reference analysis in section 13; waiting for the owner's go._
_Owned by the True HealthBar chat (see `docs/status/README.md`)._

## 1. Goal
See at a glance how much health a mob or player has, how hard each hit was, and give boss fights a boss bar that
looks good. Everything adjustable in the True settings screen, with a live preview. Mod id `true_healthbar`,
Java package `net.mavenmc.healthbar`, folder `minecraft/mods/healthbar`.

Three parts:
1. **Health bars above entities** (mobs, pets, players).
2. **Damage numbers** that rise from an entity when it is hit (and optionally green numbers when it heals).
3. **Boss bars** – vanilla boss bars restyled (vanilla look or own designs), resizable and movable.

## 2. References and licences (checked 2026-12-07)
| Mod | Licence | How we may use it |
|-----|---------|-------------------|
| YDM's MobHealthBar (owner's main reference) | All Rights Reserved | public information only (mod page, screenshots, owner's observations); no code, jar or textures. Ideas: 13 bar types, render distance, scale, name display, health numbers, show only when aggressive / damaged / looked at, blacklist |
| Bossbar (boyonk) | All Rights Reserved, server-side | public information only. Idea: any entity can get a boss bar (range, colour, style) |
| Cataclysm Boss Bar (_nArUTo_) | no licence stated; its frames come from L_Ender's Cataclysm | public information only. Idea: a unique decorated frame per boss |
| Damage Numbers (luavixen) | All Rights Reserved | public information only. Idea: simple rising number particles on every damaged entity |
| ToroHealth Damage Indicators (+ forks) | GPL-3.0 | public information only (GPL would spread to our code). Ideas: health bar animates the lost part, damage numbers |
| Health Indicators (AdyTech99) | LGPL-3.0 | public information only. Idea: no "see through walls" (fair play) |
| Jade | CC BY-NC-SA 4.0 | public information only |
| Neat (Vazkii) | code MIT, assets CC BY-NC-SA 3.0 | may read the code; no textures. Ideas: hide when not in line of sight, colour from green to red, team colours, groups stacked mobs (jockeys) |
| Mikasa Mob Health Bar (26.3, Fabric) | MIT | may read the code (target detection range, F1 hiding) |
| Simple MobHealthBars | MIT | may read the code (world rendering, smooth interpolation, line-of-sight raycast) |
| DamageNumbers (mel1x idea, Fabric up to 26.2) | MIT, fonts under their own licences | may read the code; no fonts. Ideas: styles per damage range, presets, live preview in the settings |
| Floating Damage Indicators | MIT | may read the code (colours per damage type – needs the mod on the server) |
| Boss Bar Tools | MIT | may read the code (hide boss bars by name) |

All textures (bar types, boss frames, number font if any) are our own, in vanilla pixel style. Vanilla sprites
(e.g. the boss bar and heart sprites) are referenced by id, never copied.
**YDM's MobHealthBar:** the owner does not need to send the jar – its licence forbids reading it. Screenshots of the
bar types he likes are welcome (question 3).

## 3. What already exists in MavenMC (no double work)
- **True HUD** (`docs/specs/TRUE_HUD.md`): HUD modules at the screen edge (inventory, armor, potions, ammo,
  durability, totems) with editor and module API. It has **no** health, target or boss module. True HealthBar's
  in-world bars and damage numbers are drawn **in the world above the entity**, not at the screen edge, so they are
  not HUD modules. Only the **boss bar** is a screen element → delivered as a True HUD module (section 5.3).
- **True Weapons training dummy** (`minecraft/mods/weapons/.../DummyDamageNumbers.java`): shows its own damage
  numbers and DPS above the dummy (server packet, health is refilled after every hit). True HealthBar must not
  draw a second set there → it skips `true_weapons:training_dummy` by default (question 11).
- **True Combat**: no health display. Its hits are normal vanilla damage, so damage numbers work automatically.
- **True Core / True ModMenu**: settings types Toggle, IntRange, Choice, Text, Action. No colour picker and no
  preview widget → preview through an Action button that opens our own screen (section 5.4). No Core change needed.

## 4. Scope proposal for 0.1.0 (pending section 10)

### 4.1 Health bars above entities
| # | Feature | Settings |
|---|---------|----------|
| H1 | Bar above the head, follows the entity, faces the camera | on/off |
| H2 | **When visible:** only the entity in the crosshair / all within range / only damaged / only aggressive (a mob that targets someone) / always (within the render distance) | choice; aggressive and damaged can be combined with range |
| H3 | **Range:** how far bars are drawn (blocks) and how far the crosshair "looks" for the target mode | sliders, e.g. 8–64 / 4–32 |
| H4 | **Who:** hostile mobs, passive mobs, own pets, other players, own player (third person) – each its own switch | toggles |
| H5 | **Numbers:** none / `14 / 20` / percent / hearts count | choice |
| H6 | **Name:** off / above the bar / only for named mobs | choice |
| H7 | **Bar type** (look) – a set of own designs, see question 3 | choice |
| H8 | **Size** in fixed steps (pixel-perfect, see 4.4) and height offset above the head | sliders |
| H9 | Colour: by health (green → yellow → red) or fixed per group (hostile red, passive green, pet blue, player white) | choice |
| H10 | Lost health "drains" behind the bar (short light-coloured part that shrinks), like ToroHealth | toggle |
| H11 | Hidden with F1, in spectator mode and **never through walls** (only drawn when the entity is in line of sight) | fixed |
| H12 | Block list: entity types that never get a bar (bosses with a boss bar are always skipped, 5.3) | text list |

### 4.2 Damage numbers
| # | Feature | Settings |
|---|---------|----------|
| D1 | A number rises from the entity when it loses health and fades out | on/off |
| D2 | Healing as green number | toggle |
| D3 | Whose hits: only mine / all (only mine = the entity was hit within a short time after my own attack or arrow) | choice |
| D4 | Look: colour (presets), size, rise speed, duration, outline/shadow, decimal places (2.5 or 3) | choices/sliders |
| D5 | Big hits (above a threshold) bigger and in another colour; quick hits in a row add up into one number (option) | slider/toggle |
| D6 | Numbers on players: separate switch (off by default, some servers forbid it) | toggle |

Damage numbers are computed **on the client from the health change** (works in singleplayer and on every server,
the server does not need the mod). Limits: no critical-hit or damage-type info, and damage absorbed by golden
hearts shows only when the health itself drops. A server part for exact values can come later if wanted.

### 4.3 Boss bars
| # | Feature | Settings |
|---|---------|----------|
| B1 | Bosses (entities that already have a vanilla boss bar: Wither, Ender Dragon, modded bosses) get **no** head bar – their boss bar is used | fixed |
| B2 | Boss bar style: vanilla / own variants (e.g. slim, framed, ornate) | choice |
| B3 | Own frames per boss (Wither, Ender Dragon; raid bar stays simple) like Cataclysm Boss Bar | toggle |
| B4 | Health numbers on the boss bar (none / value / percent), boss name on/off | choices |
| B5 | Size and position: as True HUD module "Boss bars" – moved and scaled in the True HUD editor; without True HUD the vanilla boss bar stays as it is | HUD editor |
| B6 | Optional: "mini-boss bars" – strong mobs without a vanilla boss bar (Warden, Elder Guardian, Ravager, …) show a boss bar while fighting them, like boyonk's Bossbar (client-side, question 8) | toggle + list |

### 4.4 "Pixel-perfect"
A bar texture pixel must always be a whole number of screen pixels, otherwise edges become blurry or uneven.
Two ways (question 2):
- **Screen mode (recommended):** the position above the head is computed in the world, the bar itself is drawn in
  the GUI layer in GUI pixels – always razor sharp, the same size at every distance (optionally smaller in steps
  further away). Still hidden behind walls (line-of-sight check).
- **World mode (like YDM):** the bar is a flat picture in the world; it gets smaller with distance and is covered by
  blocks naturally, but is only pixel-perfect at certain distances.

### 4.5 Settings and preview
- All options in the True settings screen (True ModMenu), grouped: Health bars / Damage numbers / Boss bars.
- Button **"Vorschau öffnen"** (Action setting): own screen with a mob (zombie; switch to pig/wolf/player) on the
  right and the most important options on the left; every change is shown immediately on the mob, including a
  test hit button for damage numbers and a boss bar sample. Same idea as the True HUD editor button.
- Client command `/truehealthbar` (preview, on/off) – no key binding unless wanted (question 10).

## 5. Technical outline (development decision, ADR if needed)
1. **Client-only mod** (`environment: client`), like True HUD. Health (`LivingEntity` health data) and max health
   are already synced to every client that sees the entity; nothing is needed on the server.
2. **Health bars:** Fabric world/HUD render events; positions and "who/when" filters computed once per tick for
   entities within range, drawing per frame without allocations. Line of sight with one raycast per entity per few
   ticks. Exact 26.3 API from the api-dump workflow; a Mixin only if no Fabric event fits (justified per Mixin).
3. **Boss bars:** the vanilla boss bar HUD element is replaced through Fabric's HUD element registry while our
   boss module is visible; the module reads the client boss events (name, progress, colour, style). Boss ↔ entity
   match for B1: entity types in an own tag `true_healthbar:has_boss_bar` (Wither, Ender Dragon; modded bosses can be
   added) plus matching the boss bar name with entities nearby.
4. **True HUD module** through the existing API (entrypoint `true_hud`, `suggests: true_hud`) – optional.
5. **Config** via `ManagedConfig` (True Core 0.3.0), no Core change. Colour choices as presets (Core has no colour
   picker).
6. **True ModMenu:** added as `localRuntime` for the combined test run.

## 6. Interaction with other mods
- **True Weapons:** skip the training dummy (question 11). No change in True Weapons needed.
- **True HUD:** boss bar module through the public API; no change in True HUD needed.
- **True Combat / True Accessories / True Backpacks:** none (in-game check of overlaps with True Combat's stamina
  display in the combined run).
- Other health-bar mods (Neat, YDM, …) installed at the same time would draw twice – known, not handled.

## 7. Packages (draft, after approval)
| # | Content | Owner check |
|---|---------|-------------|
| HB1 | Mod skeleton, config, health bars H1–H12 with 2–3 bar types | look at mobs, pets, players; modes, range, numbers, name |
| HB2 | Damage numbers D1–D6 | hit mobs, look and settings |
| HB3 | Boss bars B1–B5 (+ B6 if wanted), own boss frames, True HUD module | Wither / Ender Dragon, editor |
| HB4 | Preview screen, remaining bar types, icon, benchmark, CHANGELOG, 0.1.0 | final check |

## 8. Tests
Unit tests (visibility rules, range/filters, number formatting, damage from health changes incl. healing and
merging, boss name matching, config migration). Client game test: enters a world, spawns a zombie, a wolf and a
Wither (or uses a test boss bar), hits the zombie with simulated input, checks bar state and numbers, opens the
preview screen with real simulated clicks, writes a screenshot to the log. Dedicated-server check confirms the
server never loads the mod.

## 9. Performance
Target like True HUD: below 0.2 ms per frame with 50 mobs in range (measured on the CI machine,
`docs/benchmarks/`). Filters and raycasts per tick, not per frame; nothing drawn for entities out of range.

## 10. Open questions for the owner (each with a recommendation)
1. **Default "when visible":** Recommendation: *crosshair target + every mob that was damaged in the last 10 s*
   within 24 blocks; "always" only as an option.
2. **Pixel-perfect:** screen mode (always sharp, same size) or world mode (like YDM, smaller with distance)?
   Recommendation: screen mode as default, world mode as an option.
3. **Bar types:** which looks do you want? Recommendation: start with 4 own designs – (a) slim vanilla-style bar,
   (b) bar with dark frame (YDM-like), (c) hearts row like the player's hearts, (d) segmented bar (one segment per
   10 HP). Please send screenshots of your favourite YDM types; I will draw our own versions, no copies.
4. **Who by default:** Recommendation: hostile + passive mobs on, own pets on, other players **off**, own player off.
5. **Numbers default:** Recommendation: `14 / 20` (rounded to half hearts) on the bar types that have room.
6. **Damage numbers:** client-side from the health change (works on every server, no crit/damage type) – OK?
   Recommendation: yes; default "only my hits", red, small, 1 s, healing off.
7. **Boss bar variants:** global style for all boss bars plus own frames for Wither and Ender Dragon – OK? Should I
   draw them, or do you want to ask a creator for permission (e.g. Enhanced Boss Bars / Cataclysm frames)?
   Recommendation: our own designs first; if you dislike them, permission route.
8. **Mini-boss bars (B6):** Warden, Elder Guardian, Ravager (others?) show a boss bar during the fight instead of the
   head bar? Recommendation: yes, as an option, off by default.
9. **Boss bar position/size through the True HUD editor** (moves the boss bar into a True HUD module; without
   True HUD vanilla stays) – OK? Recommendation: yes.
10. **Key binding** to switch all bars on/off? Recommendation: none (command + settings only), per lessons learned.
11. **True Weapons training dummy:** skip it (the dummy keeps its own numbers + DPS)? Recommendation: yes.
12. **Through walls:** never (fair play, like Health Indicators' fair version) – OK? Recommendation: yes, no option.
13. **Extra info on the bar** (armor value, absorption/golden hearts, effects)? Recommendation: not in 0.1.0.
14. **Target panel at the screen edge** (Jade/ToroHealth style: name + bar of the mob in the crosshair as a True HUD
    module)? Not in your list. Recommendation: not now; easy to add later as a HUD module.

## 11. Owner decisions 2026-12-07 (answers to section 10)
1. Default visibility as recommended: crosshair target + mobs damaged in the last 10 s, up to 24 blocks.
2. **World mode** like YDM: the bar gets smaller with distance (no screen mode). "Pixel-perfect" = crisp textures
   (nearest filtering, whole-pixel texture layout), not constant screen size.
3. **All bar types** of YDM's MobHealthBar and of every reference mod named in section 2, including the heart
   variants, and the fonts/sizes used for damage numbers (details and limits: section 12, Q-A).
4. Who by default as recommended: hostile + passive + own pets on, other players and own player off.
5. Numbers default `14 / 20`.
6. Damage numbers **like YDM** (behaviour to be confirmed, section 12, Q-B).
7. Boss frames: own drawings, but **strictly based on the reference mods** (Cataclysm Boss Bar, boyonk's Bossbar,
   vanilla) – no invented designs.
8. Mini-boss bars: like YDM (to be confirmed, section 12, Q-B).
9. **Boss bars are a pure True HealthBar feature** – no True HUD module. Size, position and style are True HealthBar
   settings; the vanilla boss bar is restyled by True HealthBar itself. Section 4.3 B5 and section 5.3/5.4 change
   accordingly; no True HUD dependency.
10. **Key H** opens the True HealthBar settings screen directly (like YDM's bar selector on H). Free choice in the
   vanilla controls menu; never key code -1.
11. The True Weapons training dummy is skipped.
12. **Never visible through walls** – no option.
13. Extra info (armor, absorption, effects): like YDM (to be confirmed, section 12, Q-B).
14. No target panel at the screen edge.

## 12. Still open (2026-12-07)
- **Q-A Copying look-alikes:** (resolved by section 13) YDM (All Rights Reserved), Damage Numbers by luavixen (ARR) and Neat's textures
  (CC BY-NC-SA 3.0) may not be copied pixel for pixel. Plan: for every bar type of the references an own drawing
  of the same kind (same shape, layout, colours, size), drawn from the owner's screenshots. A 1:1 copy only with the
  author's written permission (like EnderPack). Fonts: only fonts with a licence that allows bundling (e.g. SIL OFL);
  the fonts bundled by DamageNumbers (mel1x, MIT) are checked one by one before use.
- **Q-B YDM behaviour:** YDM's public page does not describe its damage numbers, bosses/mini-bosses or extra info
  (armor, absorption). The owner describes or screenshots what YDM does in-game (his own observation is allowed;
  its jar is not read).
- **Q-C Screenshots:** the owner sends screenshots of all 13 YDM bar types (its H selector) and of the other
  references he wants; Claude cannot download images from mod pages in this environment.

## 13. Reference analysis (2026-12-07)
**Owner decision 2026-12-07:** the jars of YDM's MobHealthBar (fabric 26.4, 2.3.4), Damage Numbers by luavixen
(1.4.1) and boyonk's Bossbar (1.2) supplied by the owner may be read and analysed for behaviour, sizes and layout.
Nothing is copied: no code, no texture pixels. Our textures are own drawings with the same kind of shape, layout,
colours and size. The jars and screenshots stay out of the repository. (YDM's jar metadata says `CC0-1.0`, its
mod pages say All Rights Reserved – likely a template leftover; we keep treating it as ARR.)

### 13.1 YDM's MobHealthBar – behaviour
- Drawn in the world above the name-tag point, facing the camera, scale 0.025 per pixel × setting; vanilla font
  (name scaled up, health text inside the bar), full bright, depth-tested. Replaces the vanilla name tag of the mob.
- Settings: type 1–14, X/Y offset, scale (default 1.0), render distance (default 2000), on/off; show HP text,
  name, bar; filters "on aggro" (`Mob.isAggressive`), "damaged" (health < max), "hovered" (crosshair target, picked
  up to the render distance); blacklist of entity ids (default `minecraft:ender_dragon`; `minecraft:player`
  in the list controls players). Own player only in third person. Riders/invisible mobs get no bar.
- **No damage numbers, no boss bar handling, no mini-boss bars, no armor/absorption.** Wither gets a head bar
  in addition to its boss bar; the Ender Dragon is blacklisted.
- Settings screen on key H: small panel with live preview (name + bar), arrows per value, on/off button.

### 13.2 YDM bar types (to be redrawn by us, same kind)
| Type | Look | Text |
|------|------|------|
| 1 | red fill, grey rounded frame with pointed ends, dark-red empty part | HP |
| 2 | light-green fill, same grey pointed frame | HP |
| 3 | dark-red "tube" fill with highlight, olive/gold frame | HP |
| 4 | row of hearts (1 heart = 2 HP, half hearts), dark empty hearts, outline hearts | – |
| 5 | blue glossy fill, gold frame, dark-brown empty part | HP |
| 6 | ornate gold rod with three blue gem nodes (ends + middle), thin blue fill line | – |
| 7 | flat red fill, dark-brown thick frame, dark-teal empty part | HP |
| 8 | one big heart that empties from right to left (owner 2026-12-08) | – |
| 9 | one big heart that empties from top to bottom | – |
| 10 | green segmented fill with tick marks (short scale), dark grey frame | – |
| 11 | green segmented fill, longer scale with more segments | – |
| 12 | grey segmented "ruler" fill, short scale | – |
| 13 | grey segmented "ruler" fill, long scale | – |
| 14 | row of hearts like type 4 with the health text below (follows the setting, owner 2026-12-08) | text |

### 13.3 Damage Numbers (luavixen) – behaviour
- Client-side: a mixin remembers each entity's health per tick; a drop spawns a text particle (no server part).
- Only within 48 blocks; own damage hidden by default; at most 256 / 64 / 16 numbers depending on the vanilla
  particle setting.
- Starts 0.25 above the head, jumps up and sideways (towards the camera side), falls back with gravity, lives
  32 ticks (1.6 s); vanilla font, full bright, no shadow. Text one decimal, ".0" dropped (`3`, `2.5`).
- Colour by damage: below 2 gold `#FFAA00`, 2–8 blends to red `#FF0000`, 8–16 blends to dark red `#AA0000`,
  16+ dark red. Settings: on/off, own damage on/off, the three colours.

### 13.4 Bossbar (boyonk) – behaviour
Server-side command extension `/bossbar ... <entity>`: gives any living entity a vanilla boss bar (visible, range,
colour, style, darken sky, thicken fog). The look is the vanilla boss bar; no own textures.

### 13.5 Consequences for the answers in section 11
- 6: YDM has no damage numbers → True HealthBar's numbers follow luavixen's behaviour (13.3), plus the
  settings already listed in 4.2.
- 8: YDM has no mini-boss bars → none by default (like YDM).
- 13: YDM shows no extra info → none.

## 14. HB1 implementation notes (2026-12-07)
- Rendering: two client Mixins on `LivingEntityRenderer` (end of extract and submit) and one on
  `LivingEntityRenderState` (per-state bar data); justification in the Mixin classes. The bar is a flat,
  camera-facing quad set above the name-tag point, 1 bar pixel = 0.0125 blocks at 100 %, render type `text`
  (full bright, depth-tested, nearest filtering). The vanilla name tag is replaced while the bar shows the name.
- Bar textures: `tools/healthbar/make_bars.py` (own drawings, sizes as in 13.2); heart types reference the
  vanilla heart sprites by id (`textures/gui/sprites/hud/heart/*.png`), nothing copied.
- Hearts: 2 health per heart, 10 per row, at most 20 hearts (bigger mobs: max/20 per heart).
- Not in HB1: colour modes per group (H9) – the bar types have fixed colours like the reference.

## 15. HB2 implementation notes (2026-12-08)
- Damage numbers exactly as the reference behaviour in 13.3 (owner: "like YDM" → YDM has none → luavixen):
  client tick compares each living entity's health with the previous tick (no Mixin), 48-block limit, 256/64/16
  numbers by the vanilla particle setting, movement like a vanilla particle, vanilla font at 0.025, full bright,
  no shadow, drawn in Fabric's `LevelRenderEvents.COLLECT_SUBMITS`.
- Settings (like the reference): on/off, damage to the own player (off), three colours as `#RRGGBB` text
  (True Core has no colour picker). The True Weapons training dummy is skipped (it has its own numbers).
- Owner request 2026-12-08 (HB2b): second tab "Damage numbers" in the H screen with preview; numbers for own hits
  (default on), other damage (off), damage to the own player (off), healing as green "+2" (off); size 50–300 %;
  four colours as text fields. "Own hit" as far as the client can tell: attack key pressed / arm swinging within
  the last 20 ticks and the entity within 8 blocks, or an own projectile within 3 blocks in this or the last tick.
  Reset in the H screen resets only the open tab.
- Not built: crit colour (question to the owner), merging of quick hits, duration.

## 16. HB2c / HB3 start (2026-12-08)
- Real damage (owner request): in singleplayer a Mixin copies the result of `LivingEntity.getDamageAfterMagicAbsorb`
  on the integrated server (damage after armour and enchantments, before absorption and before the health is
  clamped at 0) together with the attacker; numbers then show the full hit (12 on a mob with 4 left) and "own hit"
  is exact. On multiplayer servers the client only sees health changes (limited to the health that was left) until a
  server part exists. `/kill`-style infinite damage shows the remaining health.
- Healing numbers split into "me" and "others".
- Type 15 (later the "40x ♥" option of types 8/9, see section 20): health count with one heart ("8x ❤", owner screenshot) – the number is the current health.
- Boss bars (HB3 start): True HealthBar replaces the vanilla boss bar HUD element (Fabric `HudElementRegistry`) and
  draws the vanilla sprites by id with size (50–200 %), height and an optional health text below the bar (percent
  from the bar; value from the boss entity found by name, otherwise percent) and the name switch. Own frames after
  the references (Cataclysm Boss Bar) follow.
- H screen redesigned: vanilla container style (light panel, sunken preview), three tabs above the panel, rows
  "label ◀ value ▶", sections with lines, On/Reset in the preview corner (per tab).

## 17. HB3b – boss bar styles and boss head (2026-12-08)
Owner request: more boss bar designs, copied as closely as possible from Barebones Bossbars and EEEAB's Mobs: Custom
Bossbars, and the boss head in the middle of the bar. Owner handles credits and licences (to be added by the owner).

- Setting `bossStyle` (H screen "Style ◀ ▶", True settings): `VANILLA` (default), `BAREBONES`, `IMMORTAL`,
  `NAMELESS_GUARDIAN`.
  - Barebones: the pack's 1.18 `gui/bars.png` unchanged (`textures/gui/boss/barebones.png`); background row at
    colour × 10, progress row 5 below, 182×5; the pack has no notch rows, so no notches.
  - EEEAB: the mod's four textures unchanged (frame + fill per boss). Drawn like the original mod: frame 189×35 at
    `screenWidth/2 − 94`, `y − 4` (Immortal) / `y − 8` (Nameless Guardian), fill cut to `(int)(189 × progress)`,
    name at `y − 11` in colour `0x348EBE` with shadow, next bar 37 pixels lower. Unlike the original (only its two
    bosses), the frame is used for every boss bar when chosen.
  - Cataclysm Boss Bar: its frames (`bossbar_frames.png`) are not in the supplied jar; they belong to L_Ender's
    Cataclysm (CC BY-NC-ND 4.0). Not built – owner decision needed.
- Setting `bossHead` (default off): the boss entity (nearest living entity with the bar's name, also used for the
  "300 / 300" text) is drawn facing the viewer, cut to a square around its eyes, on the middle ornament of the bar.
  No boss nearby → no head. The H preview uses the own player as the stand-in boss.
- "Preview ◀ ▶" in the boss tab only changes the colour of the preview bar (the server picks real bar colours).

## 18. HB3c – own boss bar frames (2026-12-09)
Owner decision: the Cataclysm frames belong to specific Cataclysm bosses, so they are not copied; only their style is
used. Plus five own universal designs ("design contest"). All 12 are own pixel art from
`tools/healthbar/make_boss_frames.py` (one 256x64 sheet per style: background 182x5, fill 182x5, frame 200x32 with the
bar at x 9, y 13; frame drawn at x − 100, y − 13). Each frame has a socket in the middle where the boss head sits
(a gem when the head is off). Name colour per style like Cataclysm (chat colours); the first bar starts lower when the
name would leave the screen.

| Style | Inspired by | Look |
|---|---|---|
| Ender | Cataclysm Ender Guardian | violet capsule rail, end crystals, star dust |
| Inferno | Cataclysm Ignis | gold-rimmed tech housing, bracket pillars, flames |
| Soulfire | Cataclysm Ignis (soul) | the same in soul-fire cyan |
| Abyss | Cataclysm Leviathan | black-violet housing, tendril hooks, thorns |
| Netherite | Cataclysm Netherite Monstrosity | charcoal steel, glowing seam, clamps, lava fill |
| Ancient | Cataclysm Remnant/Harbinger | sandstone and gold relic frame, scrolls, teal gem |
| Tempest | Cataclysm Scylla | pale gold rail, storm-teal crests, lightning |
| Royal | own | gold filigree on crimson, crown, fleur-de-lis ends |
| Frost | own | ice crystal housing, snow caps, icicles |
| Verdant | own | oak housing wrapped in a flowering vine |
| Blood Moon | own | dark iron with spikes, chains, blood moon |
| Arcane | own | runestone with glowing runes, floating crystals, star sigil |

## 19. HB3d – owner feedback on the frames (2026-12-09)
- Removed Frost and Verdant (too theme-bound, e.g. frost on an Ender Dragon) and Soulfire (only a recolour of
  Inferno). An old config with a removed style loads as Inferno (soulfire) or Vanilla instead of failing.
- Inferno: the end blocks are solid, the bar no longer shows through them.
- Boss head set into the design: every own frame has a 20x20 medallion in the middle (12x12 window, gem when the head
  is off). Drawing order: frame with socket → head (picture-in-picture, cut to the window) → socket rim again on top
  (sheet v 48, 40x32). Vanilla and Barebones get a 16x16 socket in vanilla greys (`socket.png`, window 10x10); the
  name and the next bar move to make room. Immortal and Nameless Guardian already carry an emblem, so they take no
  head.
- Preview head: a Wither stand-in (never added to the world) instead of the player.
- Setting `bossColor` replaces the preview-only colour row: `AUTO` (default) keeps the vanilla colour of each bar
  (Wither purple, Ender Dragon pink, raid red), the others force one colour. Fills of the own frames and the EEEAB
  fills are stored grey (normalised luminance, gamma 0.6) and tinted; Vanilla and Barebones use their colour rows.
- Remaining styles: Vanilla, Barebones, Immortal, Nameless Guardian, Ender, Inferno, Abyss, Netherite, Ancient,
  Tempest, Royal, Blood Moon, Arcane.

## 20. HB3e – heart count, Barebones colours, boss name colour (2026-12-09)
- Type 15 removed; the count is now the health text mode "40x" (`healthText` = `count`, H screen row "Health"),
  offered only for the single-heart types 8 and 9: the big heart stays exactly as it is (same size) and "40x"
  (current health) is drawn left of it, vertically centred (owner correction 2026-12-09; no extra switch). Other
  types skip the mode; if the type is changed later, "40x" shows nothing there. Boss bars never offer it. A saved
  `type_15` loads as type 8.
- Barebones: each colour row of the pack has its own design. The design now always follows the bar's own (vanilla)
  colour; a fixed `bossColor` draws the same row from a grey copy (`barebones_grey.png`, luminance per row, gamma
  0.6) tinted with the chosen colour, so only the colour changes. `AUTO` draws the original rows unchanged.
- Setting `bossNameColor`: `AUTO` (default, the colour of the style: vanilla white, EEEAB blue, own frames their
  style colour) or one of the chat colours White, Gray, Yellow, Gold, Red, Crimson, Green, Aqua, Blue, Pink, Violet.

## 21. Hide hook for other mods (request from True Accessories, 2026-12-09)
Fabric entrypoint `true_healthbar:hide` of type `java.util.function.Predicate<LivingEntity>`, read once on client
start (`HideHooks`). When any hook returns true for an entity, True HealthBar draws neither its health bar nor its
damage numbers. No code dependency in either direction. A hook that throws is disabled and logged once. First user:
True Accessories `MimicHealthBarHider` (true while a Mimic rests as a chest).

## 22. HB3f – owner feedback (2026-12-09)
- Barebones removed completely (its rows carry their own mini icons, e.g. a small Wither head, and recolouring
  changed the whole design). A saved `barebones` loads as Vanilla.
- Boss name: 3 pixels above the highest ornament of the own frames (it touched the Abyss tendrils); a recoloured
  name is centred by the width of the plain text that is actually drawn.
- Armor stands never get a health bar, name or damage numbers.

## 23. HB4 – release preparation (2026-12-09)
- Settings preview: the H screen with live previews per tab (built in HB1–HB3) replaces the planned separate preview
  screen; all bar types are done (14, type 15 became the "40x" text).
- Icon (`tools/healthbar/make_icon.py`, True ModMenu frame with a heart over a bar), `CHANGELOG.md`, version 0.1.0.
- Benchmark: `docs/benchmarks/2026-12-09-true-healthbar.md` (default 0.052 ms, heavy scene 0.287 ms per frame);
  the client game test guards 2 ms.
- Not built: B5 (True HUD module, dropped by the owner: boss bars are a pure True HealthBar feature), B3 own frames
  per boss (owner: universal frames instead), B6 mini-boss bars (optional, later approved as HB5, section 24).

## 24. HB5 – mini-boss bars (B6, owner approval 2026-12-09)
- Setting `miniBoss` (default off; H screen boss tab toggle "Mini-bosses") and `miniBossList` (entity ids, default
  `minecraft:warden, minecraft:elder_guardian, minecraft:ravager`; True settings screen).
- Client-side like the rest of the mod (the idea of boyonk's Bossbar, which is a server command): a listed mob within
  48 blocks shows a boss bar while you fight it – from the moment it is hurt or angry until 10 seconds after the last
  of it. Nearest first, at most three, drawn below the real boss bars in the chosen style, size, colour (Auto = red
  like a raid bar), health text, name colour and with its head in the socket. Its head bar is hidden meanwhile
  (B1). Entities hidden by the `true_healthbar:hide` hook are skipped.

## 25. HB6 – number fonts and decimals (owner request 2026-12-10)
- Setting `numberFont` (H screen numbers tab "Font ◀ ▶"): `VANILLA` (default), `BLOCKY` (the TrueType font "Minecrafter" 4.002 supplied by the owner 2026-12-10, used unchanged through a `ttf` font provider, size 12; only the missing `.`, `+`, `-` were added as rectangles with the font's own stroke widths; credits/licence handled by the owner), `IMPACT` (Claude's choice: bold italic 6x9 digits with a light-to-dark
  shade, a dark outline and a drop shadow – the punchy look of RPG damage numbers; replaced the first idea "Outline",
  the plain thin digits with a dark edge, which the owner rejected on 2026-12-10; a saved `outline` loads as Impact). Impact is a bitmap font
  (`tools/healthbar/make_number_fonts.py`, `assets/true_healthbar/font/impact.json`) for `0-9 . + - x`; other characters
  fall back to the vanilla font. White glyphs, tinted by the number colour.
- Setting `numberDecimals` (toggle "Decimals", default on): off shows whole numbers (4.5 → 5, 4.05 → 4; a hit
  always shows at least 1).
