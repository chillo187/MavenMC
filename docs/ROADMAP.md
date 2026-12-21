# Roadmap

Rule: **phases run one after another.** A phase starts only after explicit owner approval and ends with
a completion report. **Mod development runs as a permanent parallel track** (owner decision 2026-12-02):
new True mods are developed continuously, one chat per mod; Phase 2 closed with its third mod (True HUD, 2026-12-04). **True Combat** 0.1.0 (dodge roll) released 2026-12-04; next the full combat
system in phases C1–C6 (`docs/specs/TRUE_COMBAT_SYSTEM_PLAN.md`); weapons follow later in **True Weapons**. True Combat 0.9.0 = first CurseForge beta (owner 2026-12-21; page `docs/curseforge/TRUE_COMBAT.md`), its enchantments stay in True Combat for good. **True Backpacks** (own chat, spec `docs/specs/TRUE_BACKPACKS.md` approved 2026-12-05): backpacks with a Trinkets back slot, packages B1–B7 done; rework 2.0 after Backpacked (owner decision 2026-12-08: XP-unlocked slots, designs, rename, sort, augments Magnet/Tool belt/Quiver) in packages R1–R5, finished 2026-12-09 as 0.4.0; D1/D2 add twelve designs from Backpacked, an animated End Crystal and unlock toasts – 0.5.0, finished 2026-12-10; modules rework M1–M5 (Quiver, Tool Belt, Universal Magnet as bay modules, owner decision 2026-12-10) done → version 0.6.0 (2026-12-11). **True Accessories** (own chat, spec `docs/specs/TRUE_ACCESSORIES.md` approved 2026-12-06): Trinkets slots for head piece, glasses, necklace, elytra, two rings, belt, gloves and shoes with small attribute bonuses, chest loot, packages A1–A5 (0.1.0); special abilities from Artifacts S1–S4 with Everlasting Beef, Mimic and underground campsites (0.2.0); S5 four new pieces (0.3.0); right click to equip and the Universal Magnet name (0.3.1, finished 2026-12-10, owner-checked). Each phase document contains: goals, scope, technical requirements,
dependencies, acceptance criteria, tests, documentation, completion report.

- **True Weapons** (mod track): 0.1.0 complete 2026-12-06 (`docs/specs/TRUE_WEAPONS.md`, packages W1–W5, status `docs/status/TRUE_WEAPONS.md`); not released.
- **True HealthBar** (mod track): 0.1.0 complete 2026-12-10 (packages HB1–HB5: world health bars in 14 looks, damage numbers, boss bars in 12 styles with boss head, mini-boss bars); HB6 number fonts (Vanilla, Blocky, Impact) and decimals switch done 2026-12-10 (`docs/specs/TRUE_HEALTHBAR.md`, status `docs/status/TRUE_HEALTHBAR.md`); not released.
- **True Perspective** (mod track): 0.1.0 complete 2026-12-10 (packages P1–P5: five F5 views); 0.2.0 complete 2026-12-10 (F1 elytra flight, F2 mount steering, F3 happy ghast flight; `docs/specs/TRUE_PERSPECTIVE.md`, status `docs/status/TRUE_PERSPECTIVE.md`); CurseForge beta prepared 2026-12-10 together with True ModMenu (owner uploads).
- **True HUD** (mod track): 0.1.0 released internally 2026-12-04; 0.2.0 released internally 2026-12-12 – AmmoSource API, reference layout, Inspector after Jade (I1–I3b: details, container contents, entity data) and Pick-up Notifier after Pick Up Notifier (P1, I3c partial pick-ups, P2 Loot Journal ideas), potion style after Status Effect Bars, InspectorProvider API; CurseForge beta page prepared 2026-12-19 (owner uploads); next: own settings screen (owner decides) (`docs/specs/TRUE_HUD_INSPECTOR_PICKUPS.md`, status `docs/status/TRUE_HUD.md`); not published.
- **True Essentials** (mod track): 0.1.0 first version complete 2026-12-12 (1.0 inventory, 2.0 building, 3.0 gameplay; all checked by the owner), not released; later: trash can, tooltip rework (owner), icon.
- **True Portals** (mod track): started 2026-12-11 – all-in-one portal mod (fixes, reliable linking, custom portals, later editor and immersive view); spec approved; TP1 (Smart Return, piglin switch) done; TP2 (fixed links), TP3a (free portal shapes), TP3b (lying portals), TP4a (datapack portal types) and TP4b (portal colours) built; only obsidian frames in the world; TP8a Portal Stick + editor (info, colours) built; colour = counterpart and TP8b frequencies and TP8c name tags and TP8d portal designer and TP8e block list and TP8f Portal Control Block and TP8g blueprints and TP8h ignition built; TP5a coordinates and TP6a network hub built; blueprint control and portal looks/particles built (`docs/specs/TRUE_PORTALS.md`, status `docs/status/TRUE_PORTALS.md`); not released.
- **True Enchanting** (mod track): started 2026-12-12 – descriptions, enchanting table (reroll, items stay, level choice; the gamble stays), grindstone disenchanting, Enchanter Fix, 22 new enchantments, book look, visible effects (`docs/specs/TRUE_ENCHANTING.md`, packages E0–E11, status `docs/status/TRUE_ENCHANTING.md`); not released.
- **True Monsters** (mod track): started 2026-12-12 – own vanilla-style monsters and later bosses (owner designs the look, development builds everything); M1: Magma Monitor (working name) with model, textures, glow, animations, bite, fire breath, spawn egg; M2 (2026-12-13): Ash Guardian (heavy strike, ash shockwave), Flame Ghost (hovers, fireball), Magma Beetle (nimble, climbs); M3: Mud Blaze (blaze model, mud balls), Lantern Slime (glowing, light, swarms); M4: Forest Stag (grazing herds, ram, stomp), Root Biter (buries itself, tunnels), Blossom Moth (flowers, dive, pollen blindness); M5: Forest Spider (vanilla spider with spider thread), Ghost Stump (sleeps sitting by day, branch swing); M6: Dryad (archer like a skeleton or swordswoman like a wither skeleton), Carnivorous Plant (rooted, snaps on its stem, poison); M7: Frill Lizard (tameable and rideable mount, flees, spits, buries itself); M8: bosses Elder Ent (stationary tree, roots, face as weak spot) and Naga Queen (segmented snake) (`docs/specs/TRUE_MONSTERS.md`, status `docs/status/TRUE_MONSTERS.md`); not released.

| Phase | Name | Main outcome | Depends on |
|-------|------|--------------|-----------|
| 0 | Project Foundation | Docs, standards, ADRs, version recommendation, Phase 1 plan | – |
| 1 | Mod Development Foundation | Reproducible Fabric build, `core`, test mod, CI, baseline | 0 |
| 2 | First Mod Collection | First 2–3 real gameplay mods released as files | 1 |
| 3 | Distribution Backend | Signed catalog, file storage, release flow – local only for now; Docker on own server + domain later (separate step) | 2 |
| 4 | MavenMC Launcher | Desktop app with MS auth, instances, install/update | 3 |
| 5 | Community Platform | User modpacks from manifests, ratings, moderation | 3, 4 |
| 6 | Multiplayer Foundation | Server infra, pinned packs, account linking | 2, 3 |
| 7 | Dungeon Defense | Instanced co-op game mode | 6 |
| 8 | Monetization | Compliant cosmetic shop on own servers | 6, 7 |
| 9 | MMORPG Expansion | Persistent world | 6–8 |

## Phase 0 – Project Foundation (current)
- Goals: shared understanding, standards, version recommendation, Phase 1 plan.
- Scope: documentation only; no code, no global installs.
- Acceptance: all files listed in PROJECT_STATUS exist; owner approves recommendations.

## Interim step – Launcher UI concept (owner request, 2026-12-02) – APPROVED
Owner approved the design as the reference for Phase 4. No cart/shop element in the launcher:
purchases are not decided yet and may exist only on our servers (Phase 8).
Design-only mockup of the launcher (no code): tabs My Modpacks, Mods, Modpacks (filter: MavenMC /
Community / My Modpacks), Servers, Community (coming soon). Dark UI, cyan + purple accents,
CurseForge-like layout without ads. Purpose: clarify which metadata every mod must carry
(name, category, Minecraft version, description, cover image, changelog) before Phase 1.
Design: owner's design board (private)

## Phase 1 – see [phases/PHASE_01.md](phases/PHASE_01.md)

## Phase 3 – see [phases/PHASE_03.md](phases/PHASE_03.md) (started 2026-12-02, owner approval; local only, no Docker yet; completed and approved 2026-12-03)

## Phase 4 – see [phases/PHASE_04.md](phases/PHASE_04.md) (started 2026-12-03, owner approval)

Phases 2–9 are specified when their predecessor is completed.
