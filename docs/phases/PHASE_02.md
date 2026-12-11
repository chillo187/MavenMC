# Phase 2 – First Mod Collection

- **Status:** Completed 2026-12-04 with its third mod (True HUD), see the completion report at the end.
  New True mods continue as a permanent parallel track, one chat per mod (owner decision 2026-12-02).
- **First mod:** True ModMenu (`true_modmenu`), spec: `docs/specs/TRUE_MODMENU.md`.
- **Later in this phase (owner's list):** True Combat, True Backpacks, True Timber. True Dodge was merged into
  True Combat on 2026-12-04 (owner decision: one combat mod with switchable features; dodge roll first).
  Each gets its own spec and owner approval before implementation.

## Working method for reference mods (owner-approved approach)
- Third-party mods serve as **functional references** only. Their license is checked first.
- Permissive licenses (MIT, Apache-2.0): source may be read; adapted code keeps its license notice.
- All-rights-reserved or unknown licenses (e.g. Better Combat): only public information (descriptions,
  docs, videos, owner's observations); no reading of their code or jars.
- Every mod starts with a specification approved by the owner.

## Packages: True ModMenu
| # | Package | Result |
|---|---------|--------|
| 2.1 | Spec + owner approval | `docs/specs/TRUE_MODMENU.md` approved ✅ |
| 2.2 | Mod skeleton + buttons | `true_modmenu` project; Mods button in title and pause menu opens an empty screen ✅ (pause menu: icon button in the 26.3 icon row) |
| 2.3 | Mod list | list, icons, search, filters, sorting, badges ✅ |
| 2.4 | Details + dependencies | details panel, links, dependency status ✅ |
| 2.5 | True settings UI | settings model in True Core (`SettingsSchema`, `ManagedConfig`, `TrueConfigs`), generated screen in True ModMenu, reset, restart marker; testmod and True ModMenu use it ✅ |
| 2.6 | Third-party config screens | Mod Menu API bridge (ADR-0010) ✅ |
| 2.7 | Client game tests, performance check, release build | client game test in CI, `docs/benchmarks/2026-12-02-true-modmenu.md`, release workflow; 0.1.0 internal release ✅ (pre-release `true_modmenu-v0.1.0+mc26.3`, owner-checked 2026-12-02) |

## Result: True ModMenu 0.1.0 (2026-12-02)
All spec features F1–F15 implemented and checked in game by the owner; CI runs unit tests, server game
tests and client game tests on every push; open time ~1 ms with 55 mods
(`docs/benchmarks/2026-12-02-true-modmenu.md`). Deferred: translated validation messages, real 200-mod
measurement (Phase 6), third-party Mod Menu screens tested with real mods.

## Next mod: True Timber (owner decision 2026-12-02)
Spec `docs/specs/TRUE_TIMBER.md` approved 2026-12-02 (three felling styles, default instant). Packages 2.8–2.10
done and checked in game; owner extensions (chopping time, replanting, weak-axe rule) done. 2.11 done in CI:
client game test, combined dev run (`:mods:modmenu:runClient` loads True Timber, dev only), conflict warning,
benchmark (`docs/benchmarks/2026-12-02-true-timber.md`), icon.

## Result: True Timber 0.1.0 (2026-12-02)
Owner-checked in game (final check 2026-12-02); internal pre-release `true_timber-v0.1.0+mc26.3`.
- Features T1–T19 of the spec, incl. owner extensions: chopping time scales with trunk size, replanting
  (off by default), weak-axe rule (blunted to 1, never breaks), on/off only via settings and commands.
- Tests: 9+ unit tests, 12 server game tests (felling, sneaking, protection, grown trees, 2x2, replanting,
  chopping time, weak axe, benchmark), client game test in a real client world.
- Lessons: an invalid key binding crashed the 26.3 client and was persisted in options.txt – client game
  tests now enter a world for every client-side mod; test players have creative abilities (tool-wear checks
  follow vanilla's rule).
- Deferred: fall-animation network cost measurement, scan optimisation (per-chunk placed-log cache),
  enchantment requirement option, mangrove roots.

Later (owner decision 2026-12-02, option A): "True Performance" in measured steps after True Timber.
Sodium (Polyform Shield) code is off limits; shaders stay with Iris (compatibility instead of own shader mod);
dynamic lights as a possible own mod later.

## Next mod: True HUD (owner decision 2026-12-02)
Working title "True InventoryHUD". Spec `docs/specs/TRUE_HUD.md` approved 2026-12-02: client-only universal HUD
with 5 modules (inventory, armor, potions, ammo, durability), HUD editor and a module
API for other mods. References: InventoryHUD+ (ARR, public info only), Armor HUD (MIT). Packages 2.12–2.17.
- 2.12 done and checked in game; FPS removed on the owner's request (module is now the Ping HUD).
- 2.13 item modules checked in game; adjustments after the check (equipment removed, armor beside the hotbar,
  no backgrounds, inventory off at first).
- 2.14 Potion HUD checked in game; follow-ups: potion styles, no overlaps around the hotbar, totem counter on the
  off-hand slot (owner idea).
- 2.15 HUD editor (drag with snapping, mouse wheel size, right-click reset, `/truehud edit`, settings button) done
  in CI. Cross-mod change: True Core 0.2.0 adds `Setting.Action` (button in the settings screen); True ModMenu
  renders it and now writes back only the settings changed in its screen. True HUD and True ModMenu require
  True Core ≥ 0.2.0.
- 2.15 check: drag did not work; editor rebuilt after the owner's mock-up (grid, eye toggle); Ping HUD removed;
  cause was SDL mouse button numbers in 26.3 (fixed, client game test drives the editor with simulated mouse). Owner check OK.
- 2.16 module API for other mods (guide `docs/guides/TRUE_HUD_MODULES.md`).
- 2.17 benchmark (all modules 0.12 ms, default 0.04 ms per frame), icon, changelog; **True HUD 0.1.0 released
  internally 2026-12-04** together with True ModMenu 0.1.1 (action buttons, merge-on-save) and True Core 0.2.0
  (bundled).

### True HUD 0.1.0 – completion (2026-12-04)
- Delivered: armor (beside the hotbar), potion (3 styles), inventory, ammo, durability modules; totem counter;
  HUD editor with grid, snapping, eye, size, reset; module API for other mods; settings in True ModMenu.
- Removed after owner checks: FPS/Ping, equipment, coordinates, compass, clock.
- Tests: unit tests (layout, snapping, durability, effect time, config + migrations v1–v4), client game test
  (all modules, totem counter, vanilla icon hiding, editor with simulated mouse, API example, benchmark).
- Lessons: 26.3 mouse input uses SDL button numbers; drive screens with simulated input in client game tests.
- Later: Backpack HUD and Dodge HUD via the API from True Backpacks / True Combat.

## Packages: True Combat (mod track, own chat)
Spec `docs/specs/TRUE_COMBAT.md` approved 2026-12-04. One mod for all new combat mechanics, each switchable;
0.1.0 = dodge roll (reference Combat Roll, GPL-3.0 – public information only). Later features (rough planning):
block and parry, stamina, bending limbs, souls-like combat.
| # | Package | Result |
|---|---------|--------|
| 2.18 | Skeleton, feature switch, config, key R, networking, roll mechanic + unit/server/client game tests | done, owner-checked 2026-12-04 (roll distance 3.00 blocks in the client game test) ✅ |
| 2.19 | Enchantments Multi-Dodge, Acrobat, Longfooted | done in CI (data-driven enchantments raising three roll attributes; enchanted roll 6.00 blocks in the client game test); owner-checked 2026-12-04 ✅ |
| 2.20 | Cooldown display (own HUD element + True HUD module), client settings, sound/particles | done, owner-checked 2026-12-04 ✅ |
| 2.21 | Roll animation (start of the animation layer) | done, owner-checked 2026-12-04 ✅ (somersault + tucked limbs via two client mixins, broadcast to nearby players); replaced 2026-12-05 by Epic Fight's roll animations (forward roll turned into the direction, backward roll when rolling back, 0.63 s; owner decision; owner check OK 2026-12-05) |
| 2.22 | Client game test, benchmark, icon, CHANGELOG; 0.1.0 release | done ✅ (`docs/benchmarks/2026-12-04-true-combat.md`) |

### True Combat 0.1.0 – completion (2026-12-04)
- Delivered: feature switch framework; dodge roll (key R, server-validated, charges/cooldown, hunger, conditions,
  optional invulnerability); enchantments Multi-Dodge, Acrobat, Longfooted via three roll attributes; cooldown
  display (own element, True HUD module when present); sound, particles, not-ready click; roll animation visible
  to nearby players; `/truecombat reload`; EN/DE translations; icon; True Core 0.3.0 (`ManagedConfig.reload()`).
- Tests: unit tests (direction, start speed, recharge, charges, animation curves, config), 11 server game tests
  (charges, cooldown, conditions, hunger, invulnerability, invalid packets, enchantments), client game test
  (real key press, distance 3.00 blocks, enchanted rolls, display, animation drawn, benchmark 0.004 ms/frame).
- Reference Combat Roll (GPL-3.0): only its public description was used.
- Lessons: 26.3 has no `EntityType.PLAYER` constant (match by id); mock game-test players need `doTick()` for
  equipment attributes; True HUD's API is in its client source set (`clientCompileOnly` on its jar).
- Later (owner's list): block and parry, stamina, bending limbs, souls-like combat (Epic Fight: GPL-3.0 code,
  assets All Rights Reserved – licence question for the owner before that part).

### True Combat combat system (approved 2026-12-04, plan `docs/specs/TRUE_COMBAT_SYSTEM_PLAN.md`)
Own implementation after Epic Fight / Better Combat (public information only); PAL (MIT) as animation layer;
True Weapons connects via item component / tags / JSON.
| Phase | Content | Release | Status |
|-------|---------|---------|--------|
| C1 | ADR animation layer, weapon-type data + item mapping, attack engine, tap combos for sword/axe/fists, first animations | 0.2.0 | engine done; own animations rejected by the owner (2026-12-04). Now: Epic Fight port (ADR-0015, permission kept privately by the owner) – stage 1 = Epic Fight combo animations converted for the player model (tools/epicfight/ef_to_pal.py) + Epic Fight timings; 9 weapon types (sword, fists, greatsword, longsword, dagger, katana, tachi, spear, trident; owner decision 2026-12-05: the axe is a tool, not a weapon); owner check 2026-12-04 OK. Stage 2 = combat stances (Epic Fight hold/walk/run, joint masks as arm-only variants, client setting `combatStances`); stage 3 = bending arms and legs (Bendable Cuboids, ADR-0016) and the dev-only `/truecombat testkit` |
| C2 | Swept-OBB collision, multi-target, swing through grass, walls; slow + step forward | 0.3.0 | done 2026-12-05, owner check OK 2026-12-05: Epic Fight colliders swept along recorded swings (ADR-0017), max strikes per weapon, one durability point per target, no vanilla sweep, weapons swing through blocks without collision (empty hand still picks them), root motion (step into each attack) |
| C3 | All weapon types, hold = charged attack, dash (sprint) and jump attacks; dual daggers / dual swords (Epic Fight dual movesets) | 0.4.0 | dash/air attacks and dual wielding done 2026-12-05 (Epic Fight rules: dash after 8 sprint ticks, air attack while rising; same weapon type in both hands; off-hand phases use the off-hand item), owner check OK 2026-12-05; **hold = charged attack postponed** (owner 2026-12-05: not for now), weapon specials not planned for now; vanilla spears use the spear moveset, the mace the sword combos with its vanilla smash attack after a fall (owner 2026-12-05) |
| C4 | Guard on right click (weapon held up in front) and parry per weapon type, stagger | 0.5.0 | guard done 2026-12-05 (Epic Fight GuardSkill: sword, dual swords, greatsword, longsword, tachi, katana; stamina per blocked hit, rising penalty, guard break = stagger); **no parrying** (owner 2026-12-05); owner check OK 2026-12-05 |
| C5 | Stamina + True HUD module | 0.6.0 | done 2026-12-05 together with the guard (Epic Fight values: 15, regeneration after 30 ticks, armor weight); rolls cost stamina by default, setting "roll cost" stamina/hunger (owner 2026-12-05); roll key left Alt (owner 2026-12-05); bar below the crosshair (True HUD module); owner check OK 2026-12-05 |
| C6 | ~~Lock-on~~, trails, polish, True Weapons guide | 0.7.0 | lock-on dropped (owner 2026-12-05); done 2026-12-05: weapon trails after Epic Fight (per-animation trail windows, per-type trail; setting `weaponTrails`, owner decision), guide `docs/guides/TRUE_COMBAT_WEAPONS.md`, benchmarks (`docs/benchmarks/2026-12-05-true-combat.md`), launcher installs Bendable Cuboids; release 0.7.0 prepared |

Owner decisions 2026-12-05: the axe is a tool, not a weapon; attack rhythm = Epic Fight (a tap during an attack is
buffered, the next attack starts after the recovery); **no** lock-on and **no** Epic Fight skills/skill books;
order after the animations are smooth: C2 precise hits → C3 sprint/jump attacks, hold = charged attack, dual
weapons → C4 guard on right click. Nothing beyond the agreed list without asking the owner first. 2026-12-05: the
sword combo follows Epic Fight again (3 attacks; the 4th was not in Epic Fight's sword moveset). Open questions to
the owner for C4 answered 2026-12-05: stamina with the guard, rolls cost stamina (switchable), no parrying.
Changed 2026-12-05 after the owner's test (his intent: the weapon always visible on the body): R moves the weapon
in the hand (and a dual off-hand weapon) into a weapon slot on the body (saved with the player, synced, dropped on
death like the inventory) and draws it back into the hand or a free hotbar slot; greatsword/longsword/spear/trident
on the back, sword/dagger/katana/tachi at the belt; bare hands keep the combat fist combos; no speed bonus. Also: setting "first person view"
(weapon only by default, owner request), vanilla first person while sprinting. Owner check 2026-12-05 OK (left-hand
items, sheaths, spears). Owner decisions 2026-12-05: mace = sword combos + vanilla smash attack after a fall; hold =
charged attack not for now (moved to "later").

## Notes
- **Settings screen location (2.5):** the settings *model* is in True Core because True ModMenu and every True
  mod need it. The *screen* lives in True ModMenu, because today only True ModMenu opens it ("core holds only
  what ≥ 2 mods need today"). It moves to True Core's client source set when a second mod needs to open it
  (e.g. via a key binding).
- **Settings behaviour:** edits are checked against the config codec immediately and saved when the screen is
  closed; invalid drafts are never saved. On a dedicated server the server's own config file applies; the
  screen edits the local file (singleplayer and client settings).
- New Minecraft APIs are taken from the real 26.3 jar via the diagnostic workflow
  `.github/workflows/api-dump.yml` (runs on `tools/**` branches) when the docs do not cover them.

## Completion report (2026-12-04)
**Result:** the first three True mods are built, owner-checked in game and released internally, and they are
in the signed catalog (Phase 3): True ModMenu 0.1.1, True Timber 0.1.0, True HUD 0.1.0, with True Core 0.2.0
bundled.

| Mod | What it does | Measured | Release |
|-----|--------------|----------|---------|
| True ModMenu | mod list with search/filters, details, unified True settings screen, Mod Menu API bridge | open ~1 ms with 55 mods | 0.1.0 (2026-12-02), 0.1.1 (2026-12-04) |
| True Timber | whole-tree felling (instant / shift-down / fall), chop time by trunk size, replanting, weak-axe rule | 100-log tree: scan 4.2 ms, felling 10.6 ms | 0.1.0 (2026-12-02) |
| True HUD | armor, potion, inventory, ammo, durability modules, totem counter, HUD editor, module API | 0.04 ms/frame default, 0.12 ms all modules | 0.1.0 (2026-12-04) |

- **Shared foundation (True Core):** config system with migrations, settings model (`SettingsSchema`,
  `ManagedConfig`, `Setting.Action`) – used by all three mods.
- **Quality gates met:** `./gradlew build` with unit tests and server game tests on every push; client game
  tests that enter a real world for every client-side mod; benchmarks in `docs/benchmarks/`.
- **Process established:** spec → owner approval → packages → in-game check → release; license check of
  reference mods; one chat per mod; handover note for new mod chats.
- **Lessons:** 26.3 API details are taken from the real jar (api-dump workflow); invalid key codes crash the
  client and persist in options.txt; test players have creative abilities; 26.3 mouse input uses SDL button
  numbers; the owner does not edit config files – changed defaults need migrations, settings UI or commands.
- **Deferred (tracked in the mod sections above):** translated validation messages, real 200-mod measurement
  (Phase 6), fall-animation network cost, per-chunk placed-log cache, enchantment option and mangrove roots
  (Timber), Backpack/Dodge HUD modules via the API.
- **Next:** further mods in the parallel track (True Dodge in progress); roadmap continues with Phase 4.

## Packages: True Backpacks (mod track, own chat)
Spec `docs/specs/TRUE_BACKPACKS.md` approved 2026-12-05; status in `docs/status/TRUE_BACKPACKS.md`.
| # | Content | State |
|---|---------|-------|
| B1 | Skeleton, 5 tier items, recipes/smithing upgrades, open in hand, contents in the item, no nesting, model (EnderPack, with permission) | done 2026-12-05, owner-checked |
| B2 | Place as block, open, sneak-pickup, mining returns the item | done 2026-12-05, owner-checked |
| B3 | Trinkets back slot, sneak-equip, key B, 3D model on the back (done before B2, owner order) | done 2026-12-05, owner-checked |
| B4 | Side panel left of the inventory, pickup into the backpack | done 2026-12-06, owner-checked |
| B5 | True HUD module, icon, benchmark, CHANGELOG, 0.1.0 | done 2026-12-06, owner-checked |
| B6 | Worn backpack as inventory extension: ammunition, pick block, recipe book (owner request 2026-12-06), 0.2.0 | done 2026-12-06, owner-checked 2026-12-07 |
| B7 | Contents tooltip as slot grid, "Slot: Back", one side panel at a time with True Accessories (owner request 2026-12-07), 0.3.0 | done 2026-12-07, owner-checked |
| R1 | Rework 2.0 (owner decision 2026-12-08, spec section 12): no side panel, one backpack with designs as looks, own screen with 9 starting slots and XP-unlocked slots | done 2026-12-08, owner-checked |
| R2 | Rename and sort | done 2026-12-08, owner-checked |
| R3 | Augments: Magnet, Tool belt, Quiver (fixed bays, 30 levels each, switchable) | done 2026-12-08; icons redesigned 2026-12-09 (owner feedback), owner-checked 2026-12-09 |
| R4 | Designs per player and "Customise backpack" screen | done 2026-12-09, owner-checked 2026-12-09 |
| R5 | Polish, tests, benchmark, version – UI overhaul, polish and owner feedback (vanilla greys, dashes, pencil, 20-character names, name tag, panda mission, padlock, hold green) owner-checked 2026-12-09; magnet benchmark, CHANGELOG, version 0.4.0 | done 2026-12-09 |
| D1 | Twelve Backpacked designs (owner decision 2026-12-09): models converted to our layout, unlock challenges as in Backpacked (Vintage: all 54 slots, EIGENER VORSCHLAG), Bamboo/Turtle Shell get the new models, 5 x 3 design grid; game tests for all challenges | done 2026-12-09, owner-checked 2026-12-10 |
| D2 | Owner feedback on D1: designs centred on the back (were too low), sheep 20 % smaller, animated End Crystal on the back, "Backpack unlocked!" toast like a vanilla advancement; benchmark, CHANGELOG, version 0.5.0 | done 2026-12-10, owner-checked |
| M1 | Modules rework (spec section 13, owner decision 2026-12-10): bays hold module items, take-out button, magnet via Universal Magnet, on/off and old augment code removed | done 2026-12-10, owner check pending |
| M2 | Quiver item: 3 x 3 arrows, back slot or bay, ammunition order, quiver wheel (C), True HUD ammo source | done 2026-12-10 (owner checked 2026-12-11) |
| M3 | Tool Belt item: 3 x 3 non-stackables, belt slot or bay, tool wheel (C) | done 2026-12-11 (owner checked 2026-12-11) |
| M4 | Rendering: quiver with arrows/fill level, belt with two tools, tools at the backpack's sides, eye button (visible to all) – models from existing mods, owner picks | done 2026-12-11 (owner checked 2026-12-11) |
| M5 | Polish, tooltips, tests, benchmark, version 0.6.0 | done 2026-12-11 (owner checked 2026-12-11) |

### True Backpacks – completion (2026-12-06)
True Backpacks 0.1.0: five tiers (Leather 18, Bamboo 27, Turtle Shell 36, Diamond 45, Netherite 54 slots) with the
EnderPack model by Lupin (written permission), crafting + smithing upgrades that keep the contents, open in the hand,
place like a chest, Trinkets back slot (bundled, ADR-0018) with render on the back, key B, side panel at the
inventory, pickup into the worn backpack, optional True HUD module. Tests: unit, server game tests (contents, no
nesting, placing/mining/pick-up, drops, back slot, panel, pickup, benchmark), client game test with real input and
screenshot checks. Performance: `docs/benchmarks/2026-12-06-true-backpacks.md`. Not released (owner decision).
