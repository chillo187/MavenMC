# Specification: True Timber (`true_timber`)

- **Status:** Approved by the owner on 2026-12-02 (decisions in section 8)
- **Phase:** 2 (second mod)
- **Functional references (owner choice):**
  - *Profet's Timber* by Profet – "All rights reserved". Only public information (mod page, videos,
    owner's observations) is used; no reading of its code or jars.
  - *FallingTree* by Rakambda – LGPL-3.0. Its public README is used as feature reference. We do **not**
    copy code (copied LGPL code would have to be published under LGPL, which conflicts with our
    proprietary license, ADR-0005).
- True Timber is an independent implementation.

## 1. Goal
Chop one log of a natural tree and the whole tree comes down – with a satisfying, vanilla-style falling
animation, fair tool costs and protection for player builds. Server-authoritative; players can join with an
unmodified client.

## 2. Scope

### 2.1 MVP (version 0.1.0)
| # | Feature | Notes |
|---|---------|-------|
| T1 | Fell whole tree | breaking one log of a natural tree removes all its logs |
| T2 | Natural-tree detection | logs connected to the broken log (incl. diagonals, 2×2 giant trees) **and** a crown of natural (non-persistent) leaves; otherwise only the single block breaks |
| T3 | Neighbour separation | in dense forests only the logs of the chopped tree fall; neighbouring trees keep their logs and leaves |
| T4 | Placed-log protection | logs placed by players are never felled (positions tracked per chunk, saved with the world) |
| T5 | Sneak to chop a single log | sneaking breaks only one log (can be inverted in the settings) |
| T6 | Axe required | only axes fell trees (setting: any tool) |
| T7 | Durability | axe loses durability per felled log, Unbreaking applies; if the axe lacks durability for the whole tree, it drops to 1 durability with the item-break sound, the tree stays, and the axe never breaks (owner decision 2026-12-02) |
| T8 | Felling styles (setting, owner decision) | **Instant** (default): the whole tree breaks at once. **Shift down**: each chop takes the top log, the tree sinks until the last log. **Fall**: the tree tips over away from the player (or into free space), hits the ground and breaks apart, with vanilla particles and sounds; done with vanilla display entities so unmodified clients see it |
| T9 | Operator command | `/truetimber mode instant|shift_down|fall` changes the felling style in game |
| T10 | Leaves and attachments | leaves of the tree burst (normal leaf drops: saplings, sticks, apples); vines, cocoa, snow and similar fall too |
| T11 | Drops | drops pop out where the logs land (setting: at the player's feet) |
| T12 | Limits | maximum tree size (default 256 logs); maximum simultaneous animations per server (performance guard) |
| T13 | Per-player toggle | command `/truetimber on|off` for each player, saved per player |
| T14 | Settings | all options in the unified True settings screen (True ModMenu) and in `config/true_timber.json`; on dedicated servers the server file applies |
| T15 | Compatibility | modded trees work if their logs/leaves use the standard tags (`minecraft:logs`, `minecraft:leaves`); warning in the log if FallingTree or another tree-felling mod is installed |

| T16 | Bigger trees take longer (owner request 2026-12-02) | chopping time × logs in the trunk at the chopped height (1x1 = 1, 2x2 = 4); tool tier and Efficiency still apply; client part receives the rules from the server |
| T17 | Replanting (setting, default off – owner decision) | sapling/propagule/fungus of the same wood where the trunk stood, four for 2x2 trunks |
| T18 | On/off | global setting "True Timber active", per-player `/truetimber on|off`, sneaking; no key binding (owner decision 2026-12-02) |
| T19 | Nether fungi | crimson/warped stems with wart blocks/shroomlight as crown |

### 2.2 Later (not in 0.1.0)
- "Timber" axe enchantment (tree felling only with the enchantment), like the Enchanted Timber add-on.
- Mangrove roots as configurable extra.

## 3. Technical design
- **Server-side gameplay**, client mod part optional. Mod environment `*`; the jar works on a dedicated
  server alone and in singleplayer.
- **Hook:** Fabric API `PlayerBlockBreakEvents` (server side) – no Mixin needed for felling.
- **Tree scan:** bounded flood fill over `#minecraft:logs` from the broken block (26 neighbours), stops at
  the size limit; leaves with `persistent=false` and their `distance` property link leaves to the nearest
  log, which separates neighbouring trees. Pure logic in `main`, unit-tested on synthetic block maps.
- **Placed-log tracking:** Fabric Data Attachment API on chunks (saved with the world, synced nowhere).
  Gets an ADR because it is the first persistent world data.
- **Animation:** vanilla `block_display` entities with interpolated transformations, driven tick by tick
  on the server; removed when done or when the chunk unloads. Blocks are removed from the world at the
  start, so there is no duplication if the server stops mid-animation (drops are spawned immediately in
  that case).
- **Config:** `ManagedConfig` from True Core (settings screen generated automatically).
- **Tests:** unit tests (tree scan, separation, durability maths, limits); server game tests (fell an
  oak, sneak = single log, placed log protected, axe would break → no felling); client game test only
  for the settings screen.

## 4. Performance requirements
- Tree scan and felling must stay far below one tick (50 ms). Measured 2026-12-02: 100-log 2x2 tree – scan 4.2 ms,
  full felling 10.6 ms (`docs/benchmarks/2026-12-02-true-timber.md`).
- Animation: no measurable tick-time increase with 4 trees falling at once (benchmark workflow).
- No work while nobody is chopping.

## 5. Legal
- No Profet or FallingTree code, assets, texts or sounds. Only vanilla sounds/particles/entities.

## 6. Testing (owner)
Visual checks per package: fell different trees, giant spruce/jungle, dense forest, own wooden house
(must stay), sneak, durability, animation smoothness, settings screen.

## 7. Packages (after approval)
| # | Package |
|---|---------|
| 2.8 | Spec approval, mod skeleton, config + settings ✅ |
| 2.9 | Tree scan, instant + shift-down felling, axe/durability, sneak, placed-log protection (ADR-0011) ✅ |
| 2.10 | Falling animation, leaves, drops; commands `/truetimber on|off` and `mode` ✅ |
| 2.11 | Client game test, combined dev run with True ModMenu, conflict warning, benchmark, icon ✅; 0.1.0 release after owner check |

## 8. Owner decisions (2026-12-02)
1. Felling style: three styles selectable in the settings – realistic fall, instantaneous, shift down;
   **default: instantaneous**.
2. Sneaking chops a single log (setting can invert it).
3. Axe pays per log; a tree that would break the axe is not felled.
4. No enchantment requirement in 0.1.0 (later as an option).
5. Licensing note: code from the references is not copied (Profet: all rights reserved; FallingTree: LGPL
   would require an LGPL-compatible license for True Timber). The owner plans to publish the source later;
   the license choice is open (ADR-0005 still says proprietary).
