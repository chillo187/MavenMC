# True Combat – status

_Owned by the True Combat chat. Only that chat edits this file (see `docs/status/README.md`)._

**Current (2026-12-21):** True Combat **0.9.0 = first CurseForge beta** (owner 2026-12-21: upload as beta, he
uploads himself; page and logo `docs/curseforge/TRUE_COMBAT.md`, jar only from the workflow "Release check", which
now also attacks a husk and starts with Bendable Cuboids). Swing through and item frames owner-checked 2026-12-21.
**Enchantments Acrobat, Longfooted and Stamina stay in True Combat for good** (owner 2026-12-21, replaces the move
of 2026-12-08); they must stay compatible with True Enchanting (request below). Later per plan: charged attack (postponed 2026-12-05), mobs with movesets, players
stunned in PvP, first-person polish; known 2 ms elbow flip in 4 EFX clips. Lock-on and parrying dropped (owner
2026-12-05).

**Earlier:** True Combat 0.7.0 prepared (version, changelog), visual checks OK 2026-12-05; dodge roll uses Epic
Fight's roll animations (owner check OK 2026-12-05). Epic Fight's axe combos added for True Weapons (request from
the True Weapons chat, 2026-12-05). Requests of 2026-12-06 done: bows and crossbows (and the tag `true_combat:sheathable`) can be sheathed
flat and diagonally onto the back; back weapons sit higher and further right (greatsword tip no longer in the ground);
bench-verified. Owner check 2026-12-06: ranged on the back OK; greatsword only slightly higher than at first (backY -0.1);
longbows 20 % larger on the back (tag `true_combat:large_on_back`, optional True Weapons entries).
E1 (2026-12-06, owner decision, permission confirmed): attacks from Epic Fight Extra – smoother animations,
5-hit combos, new dash/air attacks for all weapon types (`efx_*`); timings, hit windows, hands, per-hit damage and
speeds read from Epic Fight Extra's bytecode (`tools/epicfight/efx_attacks.py`, `efx_attacks.json`, regen with
`tools/epicfight/regen_efx.sh`, jar stays with the owner). Rollback: `tools/epicfight/weapon_types.py`.
Owner check 2026-12-06 found weapon turns at attack ends, flicks after combos, spear/trident grip. Fixes (bench +
measurements): attacks play to their end (root-motion slide no longer counts as walking); converter adds keys at fast
turns and no longer wraps angles by 360° (a frame could land in the jump = flick); item bones blended in PAL's item
rotation convention; E2 stances part 1: Epic Fight Extra hold/walk/run poses (`epicfightx_stances.json`) – the EFX
attacks end in them (greatsword end vs EF hold 67°/172°, vs EFX hold 1°/4°); trident held 0.37 blocks further
along the shaft (EF trident item skin, mixin `ItemInHandLayerMixin`); test spear grip in the middle. Known: 4 EFX
clips have a 2 ms elbow flip (tachi auto3, greatsword auto3/dash, spear auto2 left arm). E1 owner check OK 2026-12-07.
Stamina wheel (owner decision 2026-12-07): one wheel = 100 points, every player starts with 25 (config
`baseStamina`), bonuses extend it to 100; roll 10 points (`staminaPerRoll`; owner 2026-12-07: 2 rolls from the start, 10 from a full wheel), blocked hits 0.5/1/1.5 … points; refills
5 points/s (`staminaRegen` 100 %), paused only 1 s after spending (attacks and holding the guard no longer stop it);
an action needs its full cost (owner 2026-12-07); emptying the wheel exhausts the player (red, no stamina actions)
until a quarter of the own wheel is back. A new roll only when the previous one has finished (13 ticks; fixed roll
chaining that looked like flying), ground only. Display setting `staminaDisplay`: bar (default, owner 2026-12-07), wheel, arrows (one
shaded arrow per 10 points; armor only raises costs, never changes the display – owner 2026-12-07); arrows sit in the armor-bar row centred over the
hunger bar, shown like a status bar in survival; wheel and bar stay at the crosshair; True HUD can move all; hunger-only roll settings marked in their tooltips. HUD `StaminaWheel` upper right of the crosshair (True HUD module
`true_combat:stamina`). No other mods' names in settings texts, log lines, mod description and code comments (owner
decision; CREDITS.md and the license notice stay, the owner maintains the credits at the end). Still to rename with
True Weapons: animation ids/files (`ef_*`, `efx_*`, `epicfight*.json`) and `tools/epicfight/`. Enchantment "Stamina" (chest armor, levels I–III,
+5 points per level, enchanting table and trades) done 2026-12-07. True Accessories and True Weapons confirmed their
parts (stamina bonuses; battle axe/hammer regenerated with EFX movesets, club gone) – checked 2026-12-07. Renamed 2026-12-08 (owner: A, True Weapons' battle axe/hammer files
changed in the same step): animation ids `ef_*` → `classic_*`, `efx_*` → `combat_*`; files `classic_combat.json`,
`classic_stances.json`, `combat_moves.json`, `combat_stances.json`, `combat_guard.json`, swings `classic.json` /
`combat.json`; tools in `tools/animations/` (`convert.py`, `extract_attacks.py`, `weapon_types.py` = combat set,
`weapon_types_classic.py`, `regen.sh` with `SOURCE_ROOT`, `regen_classic.sh`). Only functional source paths/class
names inside the tools and the mod-id checks for incompatible mods keep the original names. E2 done 2026-12-08: guard
poses, blocked-hit reactions and guard breaks from the combat set (`combat_guard.json`): sword/axe moveset → sword,
longsword and tachi → longsword, katana → uchigatana, greatsword → greatsword (break 2), spear → spear (new: the spear
can guard), two swords → dual sword; dagger, fists and trident no guard. Requests from True Weapons done 2026-12-08: swing sounds (one whoosh per hit window,
heard nearby; `swing_sound` per weapon type, `sound` per attack; ids `true_combat:weapon.swing` (default),
`weapon.swing_heavy` (greatsword), `weapon.swing_light` (dagger), `weapon.swing_sharp`, `weapon.swing_rod` (spear));
vanilla hit sounds stay (strong/weak/crit/knockback; the sweep sound is gone with vanilla's sweep, which the hit boxes
replace); axe/hammer stance in the tool (`WEAPONS_STANCE`: run `combat_run_onehand_light_alt`, True Weapons
regenerates); sheathed weapons on death: drop with the inventory, stay sheathed when a totem saves the player or with
keepInventory (attachment copied on death), game test. Tachi sheathes onto the back (request 2026-12-08,
bench-verified like longsword/greatsword). Enchantments (Acrobat, Longfooted, Stamina) live in True Combat;
owner 2026-12-08: move them to True Enchantments once that mod is done. Hit stun, step stop and close-hit fix 2026-12-08 (owner OK): mobs hit by True Combat stop and cannot
attack for (0.25 + impact*0.1) - 0.1 s (long 0.83 s; less with knockback resistance and hits in quick succession);
`impact` per weapon type (`{"value", "reach"}`, iron reference values; vanilla swords per material, mace, trident in
`Impacts`); `MobMixin` skips the AI step while stunned; players not stunned yet (PvP later). The attack's step stops
(widths*0.7 + reach) in front of the entity under the crosshair (client and server, target id in the attack
packet). Hit boxes also checked at the real position (close targets were missed). Rare miss while spamming fixed 2026-12-08: the server refused a click the client had accepted (its attack began a
tick later), so the client played an attack without hits – server buffer +5 ticks; the ending attack's last tick of
hit windows is checked when a buffered attack takes over (owner check of the rest OK). E3 bow/crossbow 2026-12-08
(owner check OK 2026-12-09 after fixes): stances from the combat set (bow: hold/walk/run; crossbow: hold/walk/run, hold while
sneaking; `combat_ranged.json`, regen in `tools/animations/regen.sh`); drawing a bow aims, letting go shoots; loading a
crossbow reloads, a loaded crossbow aims, firing shoots; aim and shot straight/up/down blended by the view pitch
(|pitch|/90, `PitchBlend`), upper body only (`RangedAnimations`, layers 950–952). Bow and crossbow are drawn in the
left hand while animated (the reference's ranged renderer; grip corrections for both); while drawing, the right hand
is on the string (the drawn bow's sprite shows the arrow). Bench: `ranged:<slot>@<pitch>@<yaw>` plays real use.
**Stamina/roll rework 2026-12-08 (owner check OK 2026-12-09; arrows redrawn after the reference, a partly covered
last arrow drawn whole):** roll always 20 (one arrow, five on a
full wheel), block always 10, start 40, exhaustion until one arrow is back; hunger mode, armor penalty, stamina-per-roll
setting, Multi-Dodge and the charge bars removed; Acrobat = +15 % stamina refill per level; arrows default display
(dark tiles, roll key as a key cap; settings: key on/off and side, arrow colour, ready sound and flash, show always
by default). New config keys `startStamina`, `staminaStyle`, `showStamina` (new defaults apply to old files).
Owner check 2026-12-08 found a second arrow (own arrow removed – the bow sprite already carries one), the bow not
pointing at the target (first person showed the stance model: bows/crossbows keep vanilla first person; third person:
the body turns with the view while aiming). Sprint attack fix 2026-12-09 (owner OK): dash attacks run their full
step (no root trace – the trailing blade never reached a close target) and start at the client's tap position (the
server's view of a runner lags; accepted within 2.5 blocks). Jump attack fix 2026-12-09/10 (owner OK 2026-12-10):
the greatsword's air window runs to 0.7 s (the slam lands after the reference's contact 0.5;
`weapon_types.py` CONTACT_FIXES); the client also sends its height, and a jump attack right after jumping counts
when the client already stands higher than the server's view. Swing through (2026-12-10, owner, like the
reference Cut Through): a weapon swings through a block without collision only when a living entity stands behind
it within reach (max(entity interaction range, weapon reach) + impact reach); otherwise the block is mined as in
vanilla (a sword cuts cobwebs) – waiting for the owner's check.

## Requests to other chats
- **To True Enchanting (2026-12-21, owner decision): True Combat's enchantments stay in True Combat for good** and
  must stay compatible. Descriptions are done (your lang files + `DescriptionTextTest`). Missing: icons and colours
  (E10, `NameStyle`) for `true_combat:acrobat` (chest/legs, stamina refill), `true_combat:longfooted` (boots, roll
  distance) and `true_combat:stamina` (chest, more stamina) – please add them in your themes and cover them in a
  test, like the descriptions. Ids, slots and levels (I–III) are permanent from the 0.9.0 beta on.
- **To True HealthBar (2026-12-12, owner request): training dummy name tags** – the "Training Dummy" names above
  dummies come from True HealthBar's bar (`HealthBarRenderer`, `showName`; range setting, default 24). Owner wish:
  a dummy's name shows only within **8 blocks**, up to **32 blocks only while aimed at directly**, and **never through
  walls** (also not the aimed one). **Only for training dummies** (owner 2026-12-12) – all other name tags and
  bars stay as they are. Not changed by this chat (True HealthBar's code).

## Replies to other chats
- **To True Essentials (2026-12-11): left click on non-living entities** – done: a left click on an entity that is no
  opponent (not a `LivingEntity`, or an armor stand: item frames, paintings, boats, minecarts, …) stays vanilla
  (`AttackClient.onAttackPressed`), so frames drop their item again; client game test with an item frame.
- **To True HUD (2026-12-08): dodge module removed** – the roll charge bars (`true_combat:dodge`, `DodgeIndicator`) are
  gone with the hunger mode (owner decision). The only True Combat module is `true_combat:stamina` (arrows with the
  roll key by default, bar or wheel); its width now includes the key cap. Please drop the `true_combat:dodge` note.
- **To True Accessories (2026-12-08):** `true_combat:max_stamina` and `stamina_regen` stay unchanged. Rolls now cost
  20 (one arrow), blocks 10, players start with 40; armor no longer changes costs.
- **To True Weapons (2026-12-08): drawn arrow** – True Combat no longer draws its own arrow (removed after the
  owner's check): the bow models keep their arrows, nothing to drop. Note for your models: while a True Combat
  animation plays, bows and crossbows are drawn in the **left** hand with the right hand's item display
  (`THIRD_PERSON_RIGHT_HAND`), turned by the reference's grip correction (`ItemInHandLayerMixin`); while drawing, the
  right hand shows no item. Please check your bows/longbows/crossbows in third person with the combined run.
- **To True Weapons (2026-12-08): new weapon type field `impact`** – `{"value": <impact>, "reach": <stop distance>}`;
  hit stun time and where the attack step stops depend on it (default 0.5 / 0). Reference values: iron axe 1.3 (battle
  axe); the hammer has no reference value (axe moveset: 1.3 suggested). Please set it in battle_axe/hammer.json.
- **To True Weapons (2026-12-08): all four requests done** – swing sounds (`swing_sound` per weapon type, `sound`
  per attack; ids `true_combat:weapon.swing`, `.swing_heavy`, `.swing_light`, `.swing_sharp`, `.swing_rod`; set
  yours in battle_axe/hammer), vanilla hit sounds checked (sweep sound only gone with vanilla's sweep); axe stance in
  `tools/animations/weapon_types.py` (`WEAPONS_STANCE`, please regenerate with the third argument); sheathed weapons
  on death (totem and keepInventory keep them sheathed, game test); tachi on the back. Note: tools moved to
  `tools/animations/` and animation ids are `classic_*` / `combat_*` now (your two files were updated with it).
- **To True Weapons (2026-12-07): club removed from the tools** – `club` entries dropped from
  `tools/epicfight/weapon_types.py` and `efx_weapon_types.py` (a regeneration no longer writes `club.json`), guide
  `docs/guides/TRUE_COMBAT_WEAPONS.md` updated.
- **To True Accessories (2026-12-07): stamina attributes done** – final ids `true_combat:max_stamina` (extra stamina
  points, 0–100; a full wheel is 100 points, players start with 25, so useful bonuses are up to +75) and
  `true_combat:stamina_regen` (extra regeneration as a fraction, +0.1 = +10 %, 0–5). Wheel = base + bonus, capped at
  100; the current stamina is cut when the maximum drops. Names translated: "Max Stamina" / "Max. Ausdauer",
  "Stamina Regeneration" / "Ausdauer-Erholung". Suggested ruby values: +5 to +15 points. No releases until all mods and the launcher are done (owner decision 2026-12-05).

## History
spec `docs/specs/TRUE_COMBAT.md` approved 2026-12-04 – one mod for all combat mechanics, each switchable; "True Dodge" merged into it; 0.1.0 = dodge roll (packages 2.18–2.22). 2.18 done and owner-checked; 2.19 (enchantments) done and owner-checked; 2.20–2.21 done and owner-checked; **True Combat 0.1.0 released internally 2026-12-04** (2.22; benchmark `docs/benchmarks/2026-12-04-true-combat.md`). Next: **combat system plan approved 2026-12-04** (`docs/specs/TRUE_COMBAT_SYSTEM_PLAN.md`, phases C1–C6; block and parry folded into C4); C1 in progress. 2026-12-04: owner switched to an Epic Fight port – True Combat is GPL-3.0 (ADR-0015), Epic Fight animation assets used with written permission (kept privately by the owner, not in the repository). Epic Fight combos checked by the owner (OK); combat stances, standstill attacks, `/truecombat testkit` (dev only) and bending arms/legs (Bendable Cuboids, ADR-0016) in main. 2026-12-05: repository is public with a fresh history (old history in the owner's private archive); wrist (item bones), quaternion blends (SlerpFade), Epic Fight attack speeds, animation bench (`AnimationBench`, workflow `bench.yml`) with exact frames matching the Epic Fight reference. Owner decisions 2026-12-05: axe = tool, Epic Fight attack rhythm, no lock-on, no skills/books; next C2 → C3 (incl. dual weapons) → C4 (guard). Smooth animations checked by the owner (spam jitter fixed). 2026-12-05: C2 (Epic Fight hit boxes from recorded swings, ADR-0017; multi-target, durability per target, swing through grass, root motion) and C3 dash/air attacks + dual wielding done; C4 guard + C5 stamina done (no parrying, rolls cost stamina, roll key left Alt), waiting for the owner's check. R = sheathe/draw into a weapon slot on the body (owner 2026-12-05, replaces the combat/travel mode) done, waiting for the owner's check. Fixes 2026-12-05 (bench-verified): left-hand items without the half-turn correction (it made them float; test models now define the left-hand display), off-hand sheath blade down, greatsword diagonal on the back, vanilla spears use the spear moveset (tag). Owner check OK 2026-12-05. Mace = sword combos + vanilla smash after a fall; hold = charged attack postponed (owner 2026-12-05). C2, C4, C5 owner check OK 2026-12-05. C6 done 2026-12-05: weapon trails (setting, owner decision), True Weapons guide, benchmarks (hit detection 0.012 ms median), launcher installs Bendable Cuboids (companion mods); True Combat 0.7.0 prepared (version, changelog), visual checks OK 2026-12-05. **No releases for now** (owner 2026-12-05): nothing is published until all mods and the launcher are done; then everything goes public together. Next: True Weapons in its own chat. Core change: **True Core 0.3.0** adds `ManagedConfig.reload()` (backward compatible; used by `/truecombat reload`).

2026-12-13 – arrow check (owner report: close arrows at partial longbow draw sometimes do no damage). Measured with a
server game test (vanilla bow and longbow, husk 1.5/2.5/4/6 blocks ahead, draw 3–45 ticks, branch
`debug/arrow-exp2`, not merged): every arrow whose flight reached the husk damaged it; misses were arrows that fell
below the husk. True Combat has no code on projectiles or on damage to mobs (its damage hooks only cover players:
roll invulnerability, guard). Findings for True Weapons: the longbow fires no arrow below ~6 ticks of drawing, and at
20 ticks (vanilla full draw) it shoots at 1.66 blocks/tick and 4.9 damage versus the vanilla bow's 3.0 and 7.9.
Vanilla rule that looks like "hit but no damage": within 0.5 s after a hit, a weaker hit does nothing and the arrow
bounces off.

2026-12-21 – CurseForge beta 0.9.0 prepared (owner: enchantments stay in True Combat, owner tests of swing through
and item frames OK, upload as beta): version 0.9.0 and changelog; guard tooltip names the spear; fabric.mod.json
description and contributors updated; release check extended for True Combat (bundled animation library loaded, one
real sword attack hits a husk, stance screenshot; extra run with Bendable Cuboids) – green on the branch (run
50854655306, all five starts); CurseForge page, credits block and logo in `docs/curseforge/`. Request to True
Enchanting: icons and colours for the three enchantments.
