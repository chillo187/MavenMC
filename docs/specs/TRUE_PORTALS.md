# Specification: True Portals

- **Status:** P0 analysis 2026-12-11; all recommendations in section 7 approved by the owner 2026-12-11. TP1 built and checked; TP2, TP3a and TP3b built (owner checks later in one go).
- **Mod:** True Portals, id `true_portals`, package `net.mavenmc.portals`, folder `minecraft/mods/portals`.
- **Chat:** True Portals (own chat).

## 1. Goal and owner rules
A vanilla-friendly all-in-one portal mod (owner concept 2026-12-11): fix the remaining portal problems, make links
reliable, and make creating, styling and managing own portals easy – for survival players, builders, server admins and
modpack makers. One shared portal core for nether, end and custom portals.

- Unchanged mode = vanilla behaviour (farms keep working). Every extra is switched on and configured separately.
- As few new blocks and items as possible; vanilla materials and existing frames first. A universal portal block and a
  Portal Stick only if they add real value.
- Owner rule 2026-12-11: where a reference mod already has working code, **take it, adapt it and optimise it** instead of
  writing it again. Licence questions are handled by the owner. Missing reference files: ask him.
- Feature rule (2026-12-08): only what the reference mods really provide; own ideas only as "EIGENER VORSCHLAG".
- Settings only through the True settings screen; no foreign mod names in visible texts.
- No commands for portals (owner 2026-12-11): inspecting and editing portals comes later as an item with a GUI.
  Propose only what the owner approved; repeat his choices back before building.

## 2. Reference analysis (P0, 2026-12-11)
Source = what was actually read. Versions are the newest the owner sent or the newest public branch.

| Reference | Version read | Code | What it really provides | Weak points we fix |
|---|---|---|---|---|
| NetherPortalFix | branch `26.3` (2026-12-05), Balm, common/Fabric | Java source | Return to the portal you came from: on OW↔Nether change the player stores (from-dim, arrival pos, origin portal pos); `NetherPortalBlock.getExitPortal` is redirected (`@ModifyExpressionValue` on `PortalForcer.findClosestPortalPosition`) to the stored portal if it is still a nether portal block (match radius 4 blocks). Server-only (vanilla clients may join). | Players only; only OW↔Nether hard-coded; per-player `ListTag` that is never pruned (grows forever, linear scan); `info` log line on every portal use; depends on Balm. |
| Passengers Portal Fix | 1.20.1 (newest) | Java source | Vehicles with passengers through portals (MC-67), game rule for the passenger cooldown. | MC-67 is fixed in vanilla since 1.21 → nothing to port; only a game test that proves it on 26.3. |
| No More Piglin Portal Spawning | Forge 1.19/1.20 | Java source | Cancels `NetherPortalBlock.randomTick` (its only job in vanilla is the piglin spawn). | All-or-nothing; we make it a setting. |
| Custom Nether Portals | NeoForge 26.1.2, 3.0.0 (jar) | bytecode | Any frame shape (flood fill in the portal plane, max 256 inner blocks, min 1×1); horizontal nether portals (own block `horizontal_nether_portal` + POI so the search finds them); shape cache (TTL 100 ticks, per dimension, invalidated near block changes); finds/creates the partner portal (search radius 128, scale 8). | Frame block hard-coded to obsidian; Architectury dependency; a second portal block. |
| Custom Portal API | Fabric 1.21.8, branch `1.21` | Java source | Builder for own portal types: frame block, target dimension, tint colour (RGB), ignition by fire / water / item / fluid / custom, forced size, flat (horizontal) portals, return dimension, Y search range, before/after-teleport events, ambience sounds. Persistent link storage (`PortalLinkingStorage`, world saved data, both directions, keyed by frame position). | Code-only registration (no datapack); saved data marks itself dirty every save; Yarn names (we translate to Mojang names). |
| Wormhole | branch `fabric-26.3` (2026-12-07) | Java source | Free portal shapes in any axis (max size setting, optional corner blocks); targets with dimension, position, yaw, name (10 chars) and dye colour; several targets per portal group, target selection and colour screens, overview screen; vehicles and passengers. | Needs stabilizer, target cells, energy cells and generators (concept: not wanted); vehicles carrying a player are refused; depends on SuperMartijn642's core lib. |
| Portality | Forge 1.18 | Java source | Multiblock portal with controller: network list, call another portal, rename, colour, private/public, show/hide in list, teleport tokens, item/fluid/energy modules, chunk loading. | Tech blocks and energy (not wanted); old version. |
| Warp Portals | 1.4.0 datapack (+ jar wrapper) | mcfunctions | Survival creation with vanilla materials: drop an ender pearl on crying obsidian → Portal Wand that remembers this place; right-click crying obsidian with the wand → portal; obsidian/crying obsidian around it enlarges the pad (any shape); breaking the entrance drops the pearl. Same dimension only, 3 … 1 000 000 blocks apart, no chunk loading. Settings: which entities travel (items, boats, carts, animals, monsters, pets, villagers), sounds. | Marker entities and per-tick selectors (slow with many portals); custom dimensions refused. |
| Nether Portal Configurator | Forge 1.20.1 (jar) | bytecode | A nether portal only lights if the nearest player (≤ 5 blocks) carries a configured item in his inventory (default nether star; not used up); otherwise cancelled with message and sound; the first success grants an advancement. | One item for all, only nether portals, no player nearby = no check. |
| Tempad | branch `26.1` (2026-05) | Kotlin source | Temporary portals (time-door entity with lifetime), saved locations, favourites, travel history, location access rights per player, upgrades and charge ("chronons"). | Kotlin; many own items. |
| Tempad With Shaders | Forge 1.20.1 (jar) | bytecode | If a shader pack is active (Iris), the portal surface is drawn as a simple textured quad instead of the special effect. | – (the idea "simple fallback with shaders" is what we need). |
| Immersive Portals | branch `1.21` = MC 1.21.1 (newest public source, 2026-04); ~69 600 lines | Java source | See-through portals with correct perspective, seamless travel, remote chunk loading, rotation/scale, any shape, portal animations, mirrors, global portals (world wrapping, dimension stack), Portal Wand (create, drag, copy), a large `/portal` command set (create, move, rotate, scale, link, wrap, dimension stack …), datapack custom portal generation (`custom_portal_gen` forms), end portal as live portal. | No public 26.x code: porting the renderer to 26.3 is a large project of its own. |
| MiniScaled | 1.20.4 | Java source | Scale boxes (walk-in boxes with a different inside size), built on Immersive Portals. | Needs the Immersive Portals core first. |

### What the 26.3 code already confirms
NetherPortalFix's 26.3 branch shows the hook points we need: `NetherPortalBlock.getExitPortal(ServerLevel, Entity, BlockPos,
BlockPos, boolean, WorldBorder)` calling `PortalForcer.findClosestPortalPosition(BlockPos, boolean, WorldBorder)`; Custom
Nether Portals 26.1.2 shows `Portal.getPortalDestination(...) → TeleportTransition` and `NetherPortalBlock.updateShape`.
Every signature is still checked with the api-dump workflow before coding.

## 3. Concept chapter → reference coverage

| Concept chapter | Covered by | Not covered (only as EIGENER VORSCHLAG) |
|---|---|---|
| 1 Fixes and vanilla tweaks | NetherPortalFix, Passengers Portal Fix (test only), No Piglin Portals, Nether Portal Configurator, Warp Portals (entity filters) | changeable portal wait time / cooldown, "no auto partner portal" switch |
| 2 Reliable linking | Smart Return: NetherPortalFix · Fixed Link: Custom Portal API link storage · Position target: Wormhole, Warp Portals · Network: Wormhole, Portality, Tempad | portal UUID independent of position, broken-link display and repair, conditional targets |
| 3 Universal Portal Creator | shapes and horizontal: Custom Nether Portals, Wormhole · portal types, colours, ignition: Custom Portal API · creation from frame / corners: Immersive Portals wand · temporary portals: Tempad · survival costs: Warp Portals, Nether Portal Configurator | presets (circle, ellipse, arch, triangle), ceiling/tilted portals without Immersive Portals |
| 4 Editor, preview, blueprints | Immersive Portals wand (client preview while placing, drag, copy) | the whole editor screen, 3D preview, gizmos, blueprints, undo/redo |
| 5 Styling | tint colour (Custom Portal API), dye colour + name (Wormhole), name/colour/hidden (Portality), shader fallback texture (Tempad With Shaders), ambience sounds (Custom Portal API) | gradients, particle editor, glow, real light, nametag designer |
| 6 Immersive view, seamless travel | Immersive Portals (1.21.1 source) | simplified "snapshot" target view |
| 7 Server admin, config | `/portal` commands (Immersive Portals), private/public (Portality), access rights (Tempad), datapack portal generation (Immersive Portals), API (Custom Portal API) | portal overview screen with search/filters, setting profiles |
| 8 Extras | mirrors, wrapping, dimension stack (Immersive Portals), scale boxes (MiniScaled), logistics (Portality) | – |

## 4. Architecture (plan)
- **Portal core (server):** one saved-data registry per world: portal record = id, dimension, inner blocks/bounds, axis,
  type, link. Index by chunk for fast lookups; written only when something changed. Links stored separately from the
  blocks (concept chapter 2), so a rebuilt portal keeps its link.
- **Vanilla first:** nether and end portals stay vanilla blocks; True Portals hooks into `NetherPortalBlock` /
  `PortalForcer` (mixins, justified per file) and only redirects the destination.
- **Server-only where possible:** TP1–TP2 run without the client mod, so vanilla clients can join (as NetherPortalFix).
- **Player data:** Fabric data attachments (persistent) instead of Balm persistent data.
- **Client:** colours, screens and (much later) rendering in the client source set only.

## 5. Packages (proposal – order decided by the owner)
| # | Content | Main reference |
|---|---|---|
| TP1 | Mod skeleton, settings page; **Smart Return** for nether portals; piglin spawning switch; game test for vehicles with passengers | NetherPortalFix, No Piglin Portals, Passengers Portal Fix |
| TP2 | **Fixed links**: a lit nether portal pair stays linked (both ways), even if a closer portal is built (no commands – owner 2026-12-11) | Custom Portal API link storage |
| TP3 | **Free nether portal shapes** incl. horizontal portals, frame block list as a setting (TP3a vertical shapes, TP3b lying portals) | Custom Nether Portals, Wormhole |
| TP4 | **Own portal types by datapack** (frame, target dimension, colour, ignition, flat) | Custom Portal API, Immersive Portals `custom_portal_gen` |
| TP5 | **Warp portals** in survival (Portal Stick / wand, same-dimension targets, entity filters) | Warp Portals |
| TP6 | **Portal network**: several named, coloured targets per portal, selection screen, private/public | Wormhole, Portality |
| TP7 | Temporary portals, lighting conditions (item / advancement) | Tempad, Nether Portal Configurator |
| later | Editor and blueprints, immersive view and seamless travel (port of Immersive Portals 1.21.1 to 26.3), mirrors, dimension stack, world wrapping, scale boxes | Immersive Portals, MiniScaled |

### TP1 in detail (approved 2026-12-11, built)
- **Smart Return:** after a player travels through a nether portal, remember "arrival portal → origin portal". When he walks
  back through the arrival portal, he comes out at the origin portal as long as it still exists; otherwise vanilla search.
  Taken from NetherPortalFix and optimised: works for every dimension pair a nether portal connects (not only OW↔Nether),
  entries keyed per arrival portal instead of a growing list (old and broken entries removed, upper limit), no log line
  per use, no Balm.
- **Piglin spawning from nether portals:** setting "on (vanilla) / off" (No Piglin Portals); default on.
- **Passengers:** client game test: a boat with a mob and a player on a horse go through a nether portal together. Own code
  only if the test fails on 26.3.
- **Tests:** unit tests for the return-entry store; server game tests: two portals close together in the nether, a second
  player builds a nearer portal – both players still return to their own origin portal; destroyed origin → vanilla.

## 6. Performance and compatibility
No chunk loading for normal portals; registry and return entries are looked up only when an entity actually changes
dimension. Disabled features register no tick handlers. Compatibility is checked with the combined True ModMenu run
(Sodium and shaders included).

## 7. Owner decisions (2026-12-11: all recommendations approved)
1. **Order:** start with TP1 (Smart Return + piglin switch + passenger test) as the first code package? *Recommendation: yes
   – it is small, server-only and the base for TP2.*
2. **Smart Return for whom:** players only (like the reference) or also mobs and items? *Recommendation: players only for
   now; animals in boats or on leads come with the player anyway.*
3. **Default:** Smart Return on by default (it is a fix), piglin spawning unchanged (on)? *Recommendation: yes.*
4. **Without client mod:** TP1/TP2 also work on a server when players have no True Portals installed? *Recommendation:
   yes (like the reference); the settings page is then only on the server/singleplayer side.*
5. **Immersive view / seamless travel:** the newest public Immersive Portals code is for 1.21.1; porting the renderer to
   26.3 is a project of its own. Put it after TP1–TP7? *Recommendation: yes, as a separate later step.*
6. **EIGENER VORSCHLAG items** in section 3 (e.g. the editor screen, portal UUIDs, broken-link display): decide later per
   package, not now? *Recommendation: yes.*

### TP1 implementation notes
- `link/SmartReturn`: hook `NetherPortalBlock.getExitPortal` → `PortalForcer.findClosestPortalPosition` (MixinExtras
  `@ModifyExpressionValue`); departure (entry block from `PortalProcessor`) remembered until
  `ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL`, then the arrival portal box is stored in the persistent,
  copy-on-death attachment `true_portals:return_links`.
- `link/PortalBox`: flood fill over portal blocks, at most 441 blocks; `link/ReturnLinks`: max 64 links, one per arrival
  portal.
- Piglin switch: `NetherPortalBlock.randomTick` cancelled at HEAD (its only vanilla job is the piglin spawn).
- Shared mixin targets: `NetherPortalBlock.getExitPortal`, `NetherPortalBlock.randomTick` (no other True mod uses them).

### TP2 – fixed links (owner decisions 2026-12-11: off by default, for everything that goes through)
- Setting "Portals stay linked" (`fixedLinks`, default off; old config files get it off automatically).
- Order of the exit choice (`link/PortalRouter`): Smart Return (players) → fixed link → vanilla.
- After a trip, each of the two portals that has no working link yet gets one (first link wins, so a new portal next
  to an existing pair never takes its way back). A link whose target portal is gone is removed on the next trip.
- Storage (`link/FixedLinkData`): saved data `true_portals:fixed_links` of the overworld, one list for all dimensions,
  one link per portal (portal = box of its blocks), chunk index for lookups. Reference: Custom Portal API's
  `PortalLinkingStorage` (one map per dimension keyed by the frame block, both directions, always dirty) – improved:
  box instead of one block, saved only after a change, no stealing of existing links, broken links removed.
- No commands (owner decision 2026-12-11: the admin commands were removed again). Portals are inspected and edited
  later with an item and a GUI (concept chapters 3–4); `FixedPortalLinks.linkOf/works/unlink` are kept for it.
- Tests: unit tests for the store; server game tests (both ways, no stealing, broken link, removing a link); client game test
  with the decoy portal (fixed links on, Smart Return off → back at A).

### TP3 – free portal shapes (in two steps)
**TP3a (built):** settings "Free portal shapes" (default off – concept: vanilla stays unchanged unless switched on),
"Frame blocks" (text, block ids separated by commas, default `minecraft:obsidian`), "Largest portal" (1–1024 inside
blocks, default 441 = vanilla's 21 × 21).
- Lighting: fire placed inside a closed frame of any form in a vertical plane opens a nether portal
  (`BaseFireBlock.onPlace`, HEAD) – covers flint and steel, fire charges, dispensers and spreading fire. Light it at the
  bottom like a vanilla portal (fire needs a block below).
- Staying open: vanilla closes a portal after a neighbour change unless it finds an obsidian rectangle; with free shapes
  on, a portal stays open while its real frame is still closed (`NetherPortalBlock.updateShape`, RETURN).
  Owner rule 2026-12-11: destroyed frame = destroyed portal. In the game a frame block can only be replaced by breaking
  it first, which closes the portal at once. The "frame still closed" check is what the later editor (Portal Stick →
  GUI) needs to change the frame of an existing portal without closing it; there are no commands for it.
- Detection `shape/FrameShape`: flood fill in the plane over four neighbours, no corners needed, fails on a wrong block
  or above the size limit. Reference: Custom Nether Portals (`PortalShapeDetector`, obsidian only, 256 blocks, shape
  cache, keeps portals when a neighbour is obsidian) – improved: frame list and size as settings, validation with the
  real shape instead of the neighbour block.
- Tests: unit tests (rectangle, any form, single block, open frame, wrong block, size limit, other plane); server game
  tests; client game test (arch lit with fire, survives a frame swap, carries the player, closes when broken).

**TP3b (built, reworked 2026-12-11):** lying nether portals (reference: Custom Nether Portals' horizontal nether portal).
- Owner decision 2026-12-11: the lying portal is vanilla's nether portal block 1:1, only lying. `LyingPortalBlock`
  extends `NetherPortalBlock` with `Properties.ofFullCopy(Blocks.NETHER_PORTAL)` – look, light, sounds, particles,
  piglins, waiting time and screen effect are vanilla's. It differs only in the lying shape (plate in the middle of the
  block), closing when its floor ring breaks (destroyed frame = destroyed portal) and the destination.
- Always registered (`true_portals:lying_nether_portal`, no item). Like every mod block, a server with True Portals
  needs True Portals on the clients too.
- Setting "Lying portals" (default off, no restart): whether fire inside a closed frame lying on the floor opens one
  (same frame list and size limit as free shapes; works even with free shapes off). A quick check (frame block within
  64 blocks straight along every direction of the plane) keeps fire outside frames cheap.
- Travel: to the closest lying portal near the scaled position (radius 16 in the nether, 128 in the overworld), else the
  closest upright portal, else a new vanilla portal is built; arrival on the frame next to a lying portal. Upright
  portals keep leading to upright portals only. Lying portals do not take part in Smart Return or fixed links yet.
- Point of interest: `PoiTypes.forState/hasPoi` mixin, as in the reference (vanilla maps only its own types).
