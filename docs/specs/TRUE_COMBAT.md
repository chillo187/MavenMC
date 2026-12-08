# Specification: True Combat (`true_combat`)

- **Status:** Approved by the owner on 2026-12-04 (decisions in section 8). **True Combat 0.1.0 (dodge roll) released internally 2026-12-04.**
- **Next:** the full combat system (combos, weapon types, collision, animations, guard/parry, stamina) follows the
  approved plan `docs/specs/TRUE_COMBAT_SYSTEM_PLAN.md` (phases C1–C6).
- **Phase:** mod track (fourth mod, own chat)
- **Idea (owner decision 2026-12-04):** one mod for all new combat mechanics instead of many small mods.
  Every mechanic is a **feature** that can be switched on/off on its own (server setting), so players and
  servers can use only parts of True Combat. Was planned as the separate mod "True Dodge".
- **Functional reference for the dodge roll (owner choice 2026-12-04):**
  - *Combat Roll* by ZsoltMolnarrr – **GPL-3.0-only** (checked 2026-12-04 on Modrinth/GitHub). Only its public
    feature description (mod page, README) is used. We do **not** read or copy its code, sounds, textures or
    animations: copied GPL code would force our mod under the GPL, which conflicts with ADR-0005.
- True Combat is an independent implementation.

## 1. Goal
New, fair combat mechanics for vanilla-style Minecraft, delivered step by step in one mod. The first feature is
a quick **dodge roll**: press a key and the player rolls a short distance in the direction they are moving.
Limited by charges and a cooldown, costs a little hunger, and can be improved with three armor enchantments.
Server-authoritative.

## 2. Scope

### 2.1 Framework (from 0.1.0)
| # | Feature | Notes |
|---|---------|-------|
| C1 | Feature switches | each mechanic has its own on/off server setting ("Dodge roll active"); a switched-off feature registers no behaviour (its enchantments stay registered but have no effect, so worlds stay valid) |
| C2 | Settings | server settings in `config/true_combat.json` (on dedicated servers the server file applies), client settings in the same screen; all in the unified True settings screen (True ModMenu), one section per feature |
| C3 | Operator command | `/truecombat reload` reloads the server settings without a restart |

### 2.2 Feature "Dodge roll" (version 0.1.0)
| # | Feature | Notes |
|---|---------|-------|
| D1 | Roll | key **R** (default, changeable in the vanilla controls). Rolls in the direction of the movement keys (forward, back, sideways, diagonal); without movement input: forward in view direction |
| D2 | Distance | base distance 3 blocks on flat ground (server setting); reduced in liquids/cobwebs by vanilla movement physics |
| D3 | Cost | **changed 2026-12-08 (owner):** a roll always costs **20 stamina = one arrow** (a full wheel of 100 = five arrows; start 40 = two arrows). No charges, no cooldown, nothing makes it cheaper or dearer (the armor penalty is gone) |
| D4 | Hunger | **removed 2026-12-08 (owner):** no hunger mode any more (it had charges, a cooldown and hunger costs) |
| D5 | Conditions | only on the ground and **not** while: using an item (eating, drawing a bow, blocking), jumping/falling, swimming or in water up to the eyes, riding, gliding with elytra, flying (creative/spectator), sleeping |
| D6 | Enchantment **Multi-Dodge** | **removed 2026-12-08 (owner):** the only bonuses are more stamina, faster stamina refill and roll distance |
| D7 | Enchantment **Acrobat** | chestplates and leggings; **since 2026-12-08** +15 % stamina refill per level (levels on both pieces add up); max III |
| D8 | Enchantment **Longfooted** | boots; +1 block roll distance per level; max III |
| D9 | Invulnerability | short invulnerability during the roll ("i-frames"): server setting, default **off** |
| D10 | Feedback | short vanilla sound and dust particles when rolling; "not ready" click when the key is pressed during cooldown (client setting) |
| D11 | Stamina display | **since 2026-12-08:** default **arrows** – one arrow per roll (20 points) on a dark tile, filling from left to right, centred over the hunger bar in the armor row, with the roll key as a small key cap beside them (client settings: show/hide the key, its side, arrow colour, sound and flash when an arrow is full, show always or only while not full). Bar and wheel stay as alternatives. With True HUD the display is the module `true_combat:stamina` |
| D12 | Roll animation | own body animation: the player model rolls; other players with the mod see it too. Built as the start of a small animation layer that later features reuse (section 2.4) |

### 2.3 Feature "Block and parry" – folded into phase C4 of `TRUE_COMBAT_SYSTEM_PLAN.md` (owner 2026-12-04); the values below are its defaults
| # | Feature | Notes |
|---|---------|-------|
| P1 | Block with swords | hold right-click with a sword: the player raises it like a shield (vanilla block pose and slowdown). Swords only – axes keep stripping logs on right-click |
| P2 | Sword block strength | melee damage from the front reduced (default 50 %); arrows and other projectiles are not blocked by swords; shields stay as in vanilla |
| P3 | Durability | each blocked hit costs the sword durability like a shield (vanilla rule) |
| P4 | Parry | a hit that lands within a short window after raising a sword **or shield** (default 0.25 s) is parried: no damage, parry sound and particles |
| P5 | Parry effect on the attacker | melee attacker is knocked back and staggered for 1 s (Slowness and Weakness); works against mobs and players |
| P6 | Parry arrows | a parried arrow or other projectile bounces off without damage |
| P7 | Anti-spam | parrying needs a short pause: after lowering the block, the next raise can parry only after 1 s (blocking still works) |
| P8 | Switches | "Block with swords" and "Parry" are separate server settings (spec C1); all values server settings |

Not in 0.2.0: own block/parry body animation (comes with the animation layer), stamina, parry with fists or
other weapons.

### 2.4 Later features (owner's list 2026-12-04 – rough planning only, each gets its own spec section and approval)
| Feature | Rough assessment |
|---------|------------------|
| **Souls-like combat** (like *Epic Fight*) | largest part: weapon movesets and attack combos, lock-on, stamina bar, hit reactions, heavy/light attacks. Needs a full own animation system for player and mobs (skeleton, keyframes, network sync) – own ADR; several months, delivered in steps |
| **Block and parry** | medium: block with weapons (not only shields), perfect parry in a short time window (stuns or opens the attacker), parry sound/effect, costs stamina or durability. Can come before the souls-like part |
| **Realistic bending limbs** | medium to large: player model with elbows and knees (split arm/leg parts) so animations look natural; base for the souls-like animations. Must stay compatible with skins and armor |
| **Stamina** (needed by the items above) | small to medium: shared stamina bar; dodge, block and attacks could cost stamina instead of hunger (setting) |
| Smaller ideas | statistics (number of rolls, distance), dodge right after an attack, mobs that dodge |

Order recommendation: dodge roll → block and parry → stamina → bending limbs → souls-like combat. The animation
layer from D12 grows with each step, so nothing is built twice. Reference mods for the later features get their
license checked before their spec (Epic Fight, Better Combat: public information only unless permissive).

## 3. Technical design

### 3.1 Block and parry (0.2.0)
- **Blocking is vanilla:** 26.3 makes blocking data-driven – any item with the item component
  `minecraft:blocks_attacks` can be raised with right-click, uses the vanilla block pose and reduces damage
  (verified in the 26.3 jar on 2026-12-04: `DataComponents.BLOCKS_ATTACKS`, `Item.getUseAnimation` → BLOCK).
  True Combat adds this component to all items in `#minecraft:swords` with Fabric's
  `DefaultItemComponentEvents.MODIFY` (no Mixin): 50 % reduction for melee from the front, projectiles excluded,
  no block delay, vanilla item damage. When "Block with swords" is off, the component is not added (needs a
  restart, marked in the settings).
- **Parry** (server): Fabric `ServerLivingEntityEvents.ALLOW_DAMAGE` – if the player is blocking (sword or
  shield) and has used the item for at most the parry window, the damage is cancelled, the attacker is knocked
  back and staggered, a projectile is deflected; sound and particles are sent from the server. The time the
  block was last lowered is tracked per player in memory for P7.

### 3.2 Dodge roll (0.1.0)
- **Mod environment `*`, required on client and server** (the key press is a client action, the roll is
  decided by the server). A player without the mod on a modded server simply cannot roll; a modded client on a
  vanilla server shows no key effect and no display.
- **Code structure:** one package per feature (`net.mavenmc.combat.dodge`, later `…parry`, …) plus a small
  shared part (`…combat.feature` for switches/settings, later `…combat.anim`). Features never depend on each
  other except through the shared part.
- **Flow:** client presses R → checks the conditions and its copy of the charges locally → starts the roll
  movement itself → sends `RollRequestPayload` (roll direction as a unit vector) → server validates feature
  switch, conditions, charges, the gap since the last roll and the vector, then charges the roll (charge,
  exhaustion, invulnerability window) → sends `DodgeStatePayload` (charges, recharge progress, limits, distance)
  to that player. The server also sends the state on join, respawn, when a charge is back and when the settings
  change. Payloads via Fabric Networking API.
- **Player movement is client-controlled in Minecraft** (the server only checks for impossible speeds), so the
  roll movement is started on the client without waiting for the server (no delay on servers with ping). Start
  speed = distance × (1 − drag of the block below), so the roll covers the configured distance on any floor
  (ice included); in shallow water half the distance. A refused request costs nothing and the client's copy
  is corrected by the server's answer. (Implementation note 2.18: this replaces "server sends the impulse".)
- **Values as attributes (package 2.19, done; reduced 2026-12-08):** own entity attributes (bonus only; base values
  from the config, added to players with Fabric's `FabricDefaultAttributeRegistry.MODIFY`): `true_combat:roll_distance`,
  `max_stamina`, `stamina_regen` (`roll_charges` and `roll_recharge` were removed with the hunger mode). The enchantments are **data-driven 26.3 enchantments** (JSON from DataGen) with the vanilla
  `attributes` effect, so armor or other mods can change the values too; the mod only reads the attributes.
  Exact 26.3 classes are taken from the real jars (api-dump workflow).
- **Enchantment availability:** enchanting table, enchanted books (villagers, loot), anvil; normal (not
  treasure); compatible with all vanilla armor enchantments.
- **State:** charges/cooldown live on the server player in memory (not saved; after rejoin all charges are
  full). No Mixin expected for the mechanic. The roll animation needs a client Mixin on the player model, with
  a justification comment; others see the roll through a small broadcast packet to nearby players.
- **Display:** own HUD element via Fabric `HudElementRegistry` (works without True HUD). Optional True HUD
  integration (`suggests`, entrypoint `true_hud`, guide `docs/guides/TRUE_HUD_MODULES.md`): when True HUD is
  present, the own element steps back and the same drawing code runs as a True HUD module, so it is never
  shown twice.
- **Config:** `ManagedConfig` from True Core (client part + server part). No True Core change expected.

## 4. Performance requirements
- Switched-off features cost nothing.
- No per-tick work for players who are not rolling and have full charges (recharge only ticks while a charge is
  missing).
- Cooldown display: below 0.02 ms per frame, no allocations in the render path (benchmark in `docs/benchmarks/`).
- Network: one small packet per roll and per state change, never per tick.

## 5. Legal
- No Combat Roll code, sounds, textures, animations or texts. Sounds and particles are vanilla; enchantment
  names are our own (owner's list).

## 6. Testing
- **Unit:** direction maths (input → world vector, diagonals normalised), recharge maths with Acrobat, condition
  checks, config round-trip, feature switch.
- **Server game tests:** roll moves the mock player ≈ distance, charges and cooldown, exhaustion added, rolls
  refused while using an item / in water / in the air / with the feature switched off, each enchantment changes
  its value, invalid packets (too fast, wrong vector) ignored.
- **Client game test:** enters a world, presses R with simulated input, checks the player moved and the
  display changes, with and without True HUD; screenshot as CI artefact.
- **Owner (visual):** feel of the roll in all directions, distance, cooldown display, enchantments from the
  enchanting table, roll animation, multiplayer with a second player.

## 7. Packages
| # | Package |
|---|---------|
| 2.18 | Mod skeleton, feature switches, config, attributes, key binding, networking, roll mechanic with server validation + server game tests |
| 2.19 | Enchantments Multi-Dodge, Acrobat, Longfooted (DataGen, translations EN/DE) + tests |
| 2.20 | Cooldown display (own HUD element + True HUD module), client settings, sound/particles |
| 2.21 | Roll animation (start of the animation layer), visible to other players |
| 2.22 | Client game test, benchmark, icon, CHANGELOG; 0.1.0 release |

## 8. Owner decisions (2026-12-04)
1. One mod **True Combat**, mod id `true_combat`, Java package `net.mavenmc.combat`, instead of a separate
   "True Dodge". Every mechanic can be switched on/off on its own. 0.1.0 contains only the dodge roll.
2. Key binding **R** by default.
3. Own roll animation (as its own package 2.21, after the mechanic can be tested).
4. Enchantment maximum levels: Multi-Dodge II, Acrobat III, Longfooted III.
5. No roll at 3 or fewer drumsticks, like sprinting (server setting).
6. Extra conditions: no roll while riding, gliding, flying or sleeping.
7. Invulnerability during the roll: server setting, default off.
8. The cooldown display works **without True HUD**; True HUD only adds moving/resizing it in the HUD editor.
9. Display default position just below the crosshair, visible on first start.
10. Later features (rough planning): souls-like combat, block and parry, realistic bending limbs (section 2.4).

## 9. Block and parry defaults (no longer a separate release; used by phase C4)
1. Only swords can block (plus shields as before); axes and other weapons not. *(yes – right-click on axes stays
   log stripping)*
2. Sword block: 50 % less melee damage from the front, arrows are not blocked by swords. *(yes)*
3. Blocked hits cost sword durability like a shield. *(yes)*
4. Parry window 0.25 s after raising sword or shield. *(yes, server setting)*
5. Parry effect: no damage; attacker knocked back and staggered for 1 s (Slowness IV, Weakness II). *(yes)*
6. Parried arrows and other projectiles bounce off. *(yes)*
7. Anti-spam: the next parry is possible only 1 s after lowering the block. *(yes)*
8. Parry feedback: vanilla sounds (shield block + a bright "ping") and spark particles, no screen effects.
   *(yes)*
9. Block pose: vanilla pose for now; an own block/parry animation later with the animation layer. *(yes)*
10. "Block with swords" and "Parry" can be switched off separately. *(yes)*
11. No reference mod: own design from your description. If you have a mod in mind that should feel the same,
    name it and its license is checked first. *(own design)*
12. Release as True Combat 0.2.0 after packages 2.23–2.25 (2.23 sword blocking, 2.24 parry, 2.25 tests,
    benchmark, release). *(yes)*
