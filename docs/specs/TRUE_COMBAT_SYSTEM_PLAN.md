# True Combat – combat system plan (proposal)

- **Status:** Approved by the owner on 2026-12-04 – all decisions in section 9 as recommended. Phase C1 started.
- **Owner request (2026-12-04):** rework the whole combat movement: animations, weapon combos, hold attack for a
  special / charged attack per weapon type, weapon types (heavy sword, dagger, hammer, katana, …), swing through
  grass, accurate weapon collision detection. References: **Epic Fight** and **Better Combat**. No new weapons in
  True Combat – those come with the later mod **True Weapons**, which must fit in without changes to True Combat.
- Builds on True Combat 0.1.0 (dodge roll, feature switches, first animation layer).

## 1. Reference analysis (2026-12-04)

### 1.1 Licences – what we may use
| Mod | Code | Assets (animations, models, sounds) | Consequence for us |
|-----|------|-------------------------------------|--------------------|
| Epic Fight (Antikythera Studios) | GPL-3.0 | All Rights Reserved | copying code would make True Combat GPL (open source); animations may not be used at all → **public information only** |
| Better Combat (ZsoltMolnarrr) | "All Rights Reserved" licence file (MIT disclaimer, no permission grant) | same | **public information only**, no code reading |
| playerAnimator (KosmX) | MIT | – | may be used / read; no longer maintained, the author points to PAL |
| Player Animation Library "PAL" (ZigyTheBird) | MIT | – | may be used as a dependency; Fabric builds for 26.x (26.3 to be confirmed) |

Loaders: Epic Fight is Forge/NeoForge only (no Fabric). Better Combat is Fabric/Forge/NeoForge and depends on
playerAnimator. Epic Fight's default key for "toggle battle mode" is **R** – the same as our roll key.

### 1.2 Better Combat – what it does (public description)
- Data-driven **weapon attributes** per item (JSON in `data/<mod>/weapon_attributes/<item>.json`, presets via
  `parent`, item components on 1.21+): attack range, two-handed, a list of **attacks (combo)** with angle,
  damage multiplier, animation, upswing, hitbox shape, conditions, sounds.
- **Accurate collision:** swing volume as an oriented box (OBB) tested with SAT against targets; several
  targets per swing; target highlight.
- **Swing through grass**, **hold to attack** (repeats), **dual wield** (alternating hands, +20 % speed),
  **two-handed** weapons block the off hand, **upswing** (wind-up before the hit), **feint** (cancel during
  wind-up), movement slowed while attacking, no mining with weapons, fallback: weapon type guessed from the item id.
- Stays close to vanilla: works in first person, no stamina, no lock-on, no hit stun.

### 1.3 Epic Fight – what it does (public description)
- **Battle mode / mining mode** (toggle or automatic by held item); own **armature player model** for complex
  animations; mob patches (mobs use the same system).
- **Weapon types with movesets:** dagger, longsword, tachi, spear, greatsword, glove, uchigatana, … plus movesets
  for vanilla swords, axes, tools, trident. Combo by tapping; **dash attack** (sprint + attack); **air attack**.
- **Innate weapon skill** per weapon with a charge gauge, fired by holding attack when full.
- **Stamina** for dodge, guard and skills; **guard**, timed **parry** (also arrows); **lock-on**; animated hits
  **stagger** the target (also the player); hit tracing along the blade path.
- Third-person action-RPG feel; heavier on performance and compatibility.

### 1.4 Conclusion
Better Combat gives the **foundation** we want (data-driven weapons, OBB hits, grass, hold, combos, first
person). Epic Fight gives the **depth** (charged/special attacks per type, dash/air attacks, stagger, stamina,
guard/parry, lock-on). True Combat combines both, as **our own implementation**, in small switchable features.

## 2. Target picture
- **Weapon in hand = combat moveset; tool in hand = vanilla.** No battle-mode key by default (optional key).
- **Tap** attack → combo of the weapon type; **hold** → charged attack of the weapon type (released when
  charged), full charge may trigger the type's special; **sprint + attack** → dash attack; **in the air** → air
  attack (e.g. hammer slam).
- Every attack has **wind-up → active → recovery**; while attacking the player is slowed and makes a small step
  forward; the next combo hit must come within a timing window.
- **Hits are computed on the server** from the attack definition: swept OBB along the swing, several targets,
  no hits through walls, grass/flowers/crops are ignored (swing through grass).
- Defence: dodge roll (done), block and parry per weapon type, stagger; stamina as an optional resource.
- Everything is **data-driven** so True Weapons (and datapacks) only add items + a type, never code in True Combat.

## 3. Architecture (modules inside `true_combat`, each a switchable feature)

### 3.1 Weapon types (data)
- `data/<ns>/true_combat/weapon_type/<id>.json`: hands (one-handed / two-handed / dual), reach, speed factor,
  `combo` (list of attacks), `charged` (hold attack), `special`, `dash`, `air`, `guard` (block/parry values),
  movement factors, sounds, trail colour.
- Attack entry: animation id, timing (wind-up / active / recovery ticks), damage multiplier, hitbox
  (`slash_horizontal`, `slash_vertical`, `thrust`, `area` with size/offset), max targets, knockback / stagger,
  step forward, sound.
- Shipped types (definitions only): **fists, sword, longsword, katana, heavy sword, dagger (dual wield), axe,
  hammer, spear, mace, trident**; more later without code changes.

### 3.2 Item → weapon type (compatibility contract for True Weapons)
Order: (1) item component `true_combat:weapon` (`{"type": "true_combat:katana", …overrides}`) – what True Weapons
uses; (2) item tags `#true_combat:weapon_type/<id>`; (3) built-in mapping of vanilla items; (4) fallback by item id
suffix (`*_katana`, `*_dagger`, …, can be switched off). True Weapons depends on nothing but this contract
(JSON + tags + component) and optionally a small Java API (`TrueCombatApi`: events "attack started / hit /
charged", register custom hitbox shapes or special effects). Guide `docs/guides/TRUE_COMBAT_WEAPONS.md`.

### 3.3 Attack engine (server-authoritative)
- Per player a small state machine (idle → wind-up → active → recovery, combo index, charge time).
- The client predicts (animation and sound start at once) and sends "attack input" (tap / hold start / release,
  view direction); the server validates timing, weapon and cooldown and runs the attack. Vanilla attack cooldown
  and damage attributes stay the base, so enchantments and other mods keep working.
- Mining with weapons follows a setting (Better Combat style "no mining with weapons" off by default).

### 3.4 Collision
- Swept OBB per tick of the active phase, SAT test against entity bounding boxes; max targets per attack;
  ray check for walls; blocks without collision (grass, flowers, crops, snow layers) never stop a swing.
- Pure maths in `main`, unit-tested; target highlight optional on the client.

### 3.5 Animation layer
- **Recommendation:** Player Animation Library (PAL, MIT) as a dependency (ADR): layered keyframe animations,
  Blockbench workflow, bendable limbs, other mods' animations do not break, first-person add-on exists.
  Fallback if PAL has no 26.3 build: extend our own layer from 0.1.0 (more work, no Blockbench import).
- Animations are **our own** (Blockbench JSON). First versions can be generated by development; for the final
  quality an animator (owner, community or paid) should polish them – see decision 10.
- The roll animation of 0.1.0 moves to the same layer.

### 3.6 Defence, stagger, stamina
- Guard and parry per weapon type (replaces the separate "block and parry 0.2.0" draft; its decisions stay as
  defaults), stagger (short stun on heavy hits / parries), stamina bar (True HUD module) used by roll, guard and
  charged attacks – each switchable.

### 3.7 Later
- Lock-on (camera), weapon trails, mobs using movesets, first-person animation polish.

### 3.8 Compatibility
- If Better Combat or Epic Fight is installed, True Combat switches its attack engine off automatically and logs
  a warning (the roll and guard stay); no double animations.
- Key bindings: no new default keys besides R (roll); battle-mode key unbound by default.

## 4. Phases (each = own packages, owner check, internal release)
| Phase | Content | Release |
|-------|---------|---------|
| C1 | ADR animation layer (PAL check), weapon-type data + item mapping, attack engine with tap combos for sword/axe/fists, first animations, server validation | 0.2.0 |
| C2 | Collision: swept OBB, multi-target, swing through grass, walls; movement slow + step forward | 0.3.0 |
| C3 | All weapon types (dagger dual wield, katana, longsword, heavy sword, hammer, spear, mace, trident); hold = charged attack; dash and air attacks | 0.4.0 |
| C4 | Guard and parry per weapon type, stagger | 0.5.0 |
| C5 | Stamina (+ True HUD module), costs for roll / guard / charged attacks | 0.6.0 |
| C6 | Lock-on, trails, polish; guide for True Weapons | 0.7.0 |
| later | Mobs with movesets, first-person polish, True Weapons mod; hold = charged attack (postponed by the owner 2026-12-05) | – |

Effort (honest): C1–C3 are the core and take several working sessions each (code plus animations and CI runs);
a complete Epic-Fight-like result is not a 1–2 day task, but every phase gives a playable result.

## 5. Performance targets
- Attack engine and collision: below 0.05 ms per attacking player per server tick; idle players cost nothing.
- Animations: no allocations per frame in our code; benchmark per phase in `docs/benchmarks/`.

## 6. Testing
- Unit: OBB/SAT maths, sweep, timing windows, JSON parsing of weapon types, item mapping order.
- Server game tests: combo timing, multi-target hits, walls, grass, two-handed off-hand rule, invalid inputs.
- Client game tests: real mouse input (tap, hold), animation drawn, first person and third person.

## 7. Legal
- No Epic Fight or Better Combat code, animations, models, sounds or texts. Feature ideas from their public
  descriptions only. PAL used as an MIT dependency with its licence notice.

## 8. Relation to existing plans
- The draft "block and parry 0.2.0" (`TRUE_COMBAT.md` section 2.3) is folded into phase C4.
- True Combat 0.1.0 (dodge roll) stays as it is.

## 9. Owner decisions (2026-12-04: all as recommended)
1. Own implementation, no code or animations from Epic Fight / Better Combat; True Combat stays private.
   *(yes)* – alternative: True Combat open source under GPL to copy Epic Fight code (animations still not allowed).
2. Animation layer: PAL (MIT) as a dependency, own layer only as fallback. *(PAL, after checking the 26.3 build)*
3. Mode: weapon in hand = combat moveset automatically, no toggle key by default. *(yes)*
4. Feel: Better Combat as the base (works in first person, light), Epic Fight elements (stagger, stamina,
   lock-on) as switchable features on top. *(yes)*
5. Controls: tap = combo, hold = charged attack (full charge = special), sprint + attack = dash attack,
   attack in the air = air attack. *(yes)*
6. Weapon types shipped as definitions: fists, sword, longsword, katana, heavy sword, dagger, axe, hammer, spear,
   mace, trident. *(yes – add or remove names)*
7. True Weapons connects via item component / tags / JSON (no code dependency needed). *(yes)*
8. "Movement" means for us: slowed while attacking, small step forward per attack, roll, dash and air attacks,
   lock-on later. *(as listed; owner 2026-12-04: "alles wie empfohlen")*
9. Block and parry becomes part of phase C4 instead of its own 0.2.0. *(yes)*
10. Animations: development makes the first versions; final polish by an animator (you, community or paid –
    your decision on costs). *(start with ours, decide later)*
11. If Better Combat or Epic Fight is installed, the True Combat attack engine switches off. *(yes)*
12. Phase order C1 → C6 as in section 4. *(yes)*
