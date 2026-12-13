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
| TP3 | **Free nether portal shapes** incl. horizontal portals, always obsidian frames (TP3a vertical shapes, TP3b lying portals) | Custom Nether Portals, Wormhole |
| TP4 | **Portal types by datapack** as templates for the editor (TP4a) and **portal colours** (TP4b) | Custom Portal API, Immersive Portals `custom_portal_gen` |
| TP5 | **Warp portals** in survival (Portal Stick / wand, same-dimension targets, entity filters) | Warp Portals |
| TP6 | **Portal network**: several named, coloured targets per portal, selection screen, private/public | Wormhole, Portality |
| TP7 | Temporary portals, lighting conditions (item / advancement) | Tempad, Nether Portal Configurator |
| TP8 | Portal Stick + editor (Basic/Advanced mode) – section 8.3 below | owner concept 2026-12-11, Immersive Portals wand |
| TP9 | Blueprints – section 8.4 | owner concept 2026-12-11 |
| TP10 | Appearance system: surface presets, full visual configuration – section 8.5 | owner concept 2026-12-11, Custom Portal API colours |
| TP11 | Nametag system – section 8.6 | owner concept 2026-12-11, Portality/Wormhole names |
| TP12 | Remaining link modes – section 8.2 | owner concept 2026-12-11, references in section 3 |
| TP13 | Server admin: global portal manager – section 8.7 | owner concept 2026-12-11 |
| TP14 | Feature presets (user profiles) – section 8.8 | owner concept 2026-12-11 |
| later | Immersive view and seamless travel (port of Immersive Portals 1.21.1 to 26.3) with performance profiles (section 8.9), mirrors, dimension stack, world wrapping, scale boxes | Immersive Portals, MiniScaled |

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
**Owner rule 2026-12-11: in the game world only obsidian frames make portals** (any shape and size, upright or
lying); the former setting "Frame blocks" was removed. Other frame blocks and custom portals come only through the GUI
editor (TP8).

**TP3a (built):** settings "Free portal shapes" (default off – concept: vanilla stays unchanged unless switched on),
"Largest portal" (1–1024 inside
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
  (obsidian ring, same size limit as free shapes; works even with free shapes off). A quick check (frame block within
  64 blocks straight along every direction of the plane) keeps fire outside frames cheap.
- Travel: to the closest lying portal near the scaled position (radius 16 in the nether, 128 in the overworld), else the
  closest upright portal, else a new vanilla portal is built; arrival on the frame next to a lying portal. Upright
  portals keep leading to upright portals only. Lying portals do not take part in Smart Return or fixed links yet.
- Point of interest: `PoiTypes.forState/hasPoi` mixin, as in the reference (vanilla maps only its own types).

### TP4 – own portal types by datapack (owner approved 2026-12-11, recommendations 1–4)
Steps: **TP4a** loading (built), **TP4b** portal colours (built). Owner rule 2026-12-11: datapack types do not open
portals in the game world (no ignition); they are templates that the GUI editor uses later. TP4c/TP4d (ignition and
travel per type) were dropped.

**TP4a – loading (built).** Datapack registry `true_portals:portal_type`, files
`data/<namespace>/true_portals/portal_type/<name>.json` (pattern of True Combat's weapon types). Sent to clients only
when it has entries (`SKIP_WHEN_EMPTY`), so servers without portal types still accept players without the mod. When the
server starts every type is checked; a type with an unknown block or dimension is skipped with a log line.
No shipped types (vanilla stays unchanged). Example:
```json
{
  "frame": ["minecraft:glowstone"],
  "from": ["minecraft:overworld"],
  "to": "minecraft:the_end",
  "scale": 1.0,
  "color": "#E0C040",
  "shapes": { "upright": true, "lying": false }
}
```
Fields: `frame` (required, block ids), `to` (required, dimension), `from` (default overworld), `scale` (1/64–64,
default 1), `color` (`#RRGGBB`, absent = vanilla look),
`shapes` (`upright` default true, `lying` default false). Later (TP7): events, sounds, conditions.

**TP4b – portal colours (owner approved 2026-12-11, "Vorschlag 2" + improvements A and B; built).**
- The colour is a block-state property `portal_color` (`vanilla` + the 15 other dye colours; purple dye = `vanilla`) of
  the vanilla nether portal block, added with a `createBlockStateDefinition` mixin (pattern of Portals: Relinked). The
  lying portal inherits it. No extra block per colour, no block entity, no per-tick cost.
- Textures: Portals: Relinked's coloured portal textures, brightness/contrast adjusted to the vanilla portal (improvement
  A), `assets/true_portals/textures/block/nether_portal_<colour>.png`. The vanilla blockstate file
  `assets/minecraft/blockstates/nether_portal.json` maps `vanilla` to the vanilla models.
- Right-click a portal with a dye: the whole connected portal takes the colour, one dye used in survival, vanilla dye
  sound (improvement B). The same colour again does nothing.
- Client (pattern of Colored Nether Portals 26.3): portal particles (only those spawned by a coloured portal, so ender
  pearls/endermen stay purple), the portal screen effect and the loading screen show the colour. No network packet –
  the colour is part of the block state.
- A portal built at the destination gets the colour of the entry portal.
- Later: the same 16 colours in the GUI editor; free RGB colours and "same colour links" with the link modes
  (improvement C, owner 2026-12-11).

### TP8 – Portal Stick + GUI editor (owner 2026-12-11, step by step)
**TP8a (built):** item `true_portals:portal_stick`, creative inventory (tab "Tools & Utilities"; at first without recipe – owner
decision A; recipe since TP8d). Right-click on a portal (upright or lying) → the server sends the portal's data (`PortalInfoPayload`), the
client opens the editor (basic mode):
- Portal: upright/lying, width × height, number of portal blocks, dimension and position.
- Colour: 16 swatches (original purple + 15 dye colours); a click recolours the whole portal, always free (owner decision
  B). The client sends `SetPortalColorPayload`; the server checks the stick in a hand, reach, loaded chunk and portal
  block, recolours and sends the new state back.
- Link (display only): fixed link with target (and whether the target still exists), otherwise "not linked yet" /
  vanilla search / lying portal search, plus the Smart Return setting.
- Everyone may edit every portal for now (owner decision C); owners and permissions come later.
**Colour = counterpart (built, owner 2026-12-12):** a portal only leads to portals of its own colour. The vanilla search
(`PortalForcer.findClosestPortalPosition`, extra filter on the POI candidates – pattern of Portals: Relinked), the lying
portal search, Smart Return and fixed links only accept portals of the traveller's colour; without one a new portal in
that colour is built. Purple behaves exactly like vanilla. Recolouring a linked portal (dye or editor) removes its fixed
links after a warning: in the editor a confirmation screen, with a dye a second click within 5 seconds.

**TP8b – frequency (approved 2026-12-12, built):** a 4-digit code (0000–9999) in the editor; two portals with the same code
are linked anywhere, across dimensions, without scaling; it beats colour, Smart Return and fixed links. A code is used by
at most two portals ("frequency already in use"); a portal whose code has no partner does not teleport and shows
"frequency 1234: no counterpart". Networks with several targets come with TP6.
Built as: SavedData `true_portals:frequencies` (code, dimension, portal box, anchor block), `NetherPortalBlock.getPortalDestination`
HEAD (cancellable, before the colour journey) and the lying portal's destination; arrival inside the upright counterpart
or beside the lying one. A destroyed portal loses its code (checked on use; an unloaded counterpart is loaded on travel).
Editor: frequency field (4 digits), "Set" / "Remove", counterpart shown with dimension and position.
**TP8c – name tags (owner 2026-12-12, built):** editor tab "Name tag": name (up to 32 characters), text colour (white,
portal colour – follows recolouring – or one of the dye colours, vanilla sign text colours), visibility (up to 8/16/32/64
blocks, or only when aimed at) and "shows: name / destination" ("→ Village": the frequency counterpart's name, else its
dimension; without frequency the other dimension). A tag with a range is a vanilla text display entity (tag
`true_portals.label`, billboard centre, view range = blocks / 64 of the entity distance) above the top frame or above a
lying portal's middle; "only when aimed at" has no entity: the client draws it under the crosshair (HUD element, the
server sends the dimension's aim tags). SavedData `true_portals:labels`; every 40 ticks loaded tags are updated
(colour, destination) and tags of destroyed portals are removed with their text. The editor now has three tabs
(General, Frequency, Name tag) so it fits a GUI of 270 pixels height (replaced by the designer in TP8d).
### TP8 designer plan (owner 2026-12-12)
The editor becomes a **portal designer** (owner screenshots): a large live preview in the middle, below it rows with
◀ ▶ for colour, frame block, form, destination, frequency, ignition (on/off/method) and name; the frame block is chosen
in a block list like the creative inventory (categories, search). Two ways out: **"Place blueprint"** (hologram that
survival players build block by block; in creative also **"Finish now"**) and **"Build directly"** at the marked spot.
Opening: Portal Stick on an existing portal = edit it; a new **Portal Control Block** (placed, right-clicked) opens the
designer for a **new** portal (owner decision 2026-12-12; replaces "no portal controllers" in 8.1 for this purpose).
Portal Stick recipe (shapeless): stick + obsidian + ender pearl. Frame blocks (decision A): only full, solid cubes
without block entity, not falling. A broken custom frame closes the portal like obsidian (decision C).
Steps: **TP8d** designer for existing portals (built) · **TP8e** block list with creative categories · **TP8f** new
portal: Portal Control Block, form/size/orientation, "Build directly" · **TP8g** blueprints (hologram, survival
building, "Finish now") · **TP8h** ignition per portal. 3D preview later (first a flat front view – the GUI 3D block
rendering of 26.3 is untested).

**TP8d (built):** designer window (300 × 262): preview with the real textures (frame block sprite, animated portal
texture in its colour; front view, top view for lying portals; the server sends a bit mask of the portal blocks), info
line, rows colour ◀ ▶ (confirmation for linked portals), frame (block list with search, creative only – in survival it
would turn obsidian into any block for free), name (✔ apply, ⚙ name tag settings screen), frequency, destination
(display). Frame change: SavedData `true_portals:frames` (box + block); every in-plane neighbour (corners included) of
the old frame block is replaced without neighbour shape updates; `NetherPortalBlock.updateShape` / the lying portal keep
an editor-made portal open while its frame is closed in its block; obsidian again removes the entry.

**TP8e (built):** the frame block list has the creative inventory's categories as tabs (icons and order of the creative
tabs of type CATEGORY, contents rebuilt like the creative inventory does, only categories with allowed blocks) plus
"All blocks"; the search filters inside the chosen tab; the current frame block is marked.

**TP8f (built, owner decisions 2026-12-12):** block `true_portals:portal_control` ("Portal-Control-Block", creative
inventory, recipe since TP8g – C; drops itself, pickaxe). It stores the direction the player looked
when placing it; right-click opens the designer for a **new** portal (`OpenDesignerPayload`): preview, ◀ ▶ for form
(rectangle, arch, circle), orientation (north–south, east–west, lying; default = across the view direction – B), width
and height (inner size 1–21; depth for lying), colour, frame block (block list), name and frequency. "Build directly"
(creative only, checked again by the server): the control block is the middle of the bottom frame and becomes a frame
block (A); an upright portal stands across the facing, a lying one lies on the control block's level and reaches away from
the player; frame = every in-plane neighbour of the form (corners included). Nothing is overwritten (every cell must be
air or replaceable, else "space taken"). The portal is remembered in `true_portals:frames` (also obsidian), so designed
arches and circles stay open without the free-shapes setting.

**TP8g (built, owner decisions 2026-12-12):** "Place blueprint" in the designer for a new portal (survival and creative):
the blueprint (SavedData `true_portals:blueprints`) is shown as a hologram of vanilla block display entities (tag
`true_portals.blueprint`): every missing frame block as a small glowing copy, the surface as the portal block in its
colour (decision A; a full-size ghost preview can follow later). Players set the real blocks (wrong blocks do not count);
fire inside the finished frame (`BaseFireBlock.onPlace`, before free shapes and vanilla) opens the designed portal with
colour, name and frequency, the control block becomes the bottom frame. Right-click on the control block shows the
blueprint (read only) with its progress, "Finish now" (creative) and "Cancel blueprint"; breaking the control block ends
the blueprint. Holograms are synced every 20 ticks for loaded blueprints. Recipe of the control block (decision B):
obsidian in the corners, amethyst shards at the sides, an ender pearl in the middle.

**TP8h (built, owner decision 2026-12-12):** the designer for a new portal has a row "Light" (◀ ▶) for the blueprint:
fire (default, as before), item (chosen in an item list like the block list; right-click on the finished frame, one item
used up in survival), water or lava (pour a bucket into / on the finished frame; the bucket is emptied in survival, no
fluid is placed) or automatic (opens as soon as the last frame block is set, checked with the hologram sync). Methods as
in Custom Portal API. "Build directly" opens at once; obsidian portals in the world keep vanilla fire.

### Designer rework after the owner's first look (2026-12-12)
- Texts on the light panels without black shadow (readability); "Purple" instead of "Original (purple)"; form **heart**.
- New-portal preview: the control block's cell blinks; the hint text is gone. The frame row is a button that shows the
  chosen block; the frame list offers only the creative tabs building, coloured and natural blocks.
- Ignition: "Light: on/off" plus a button with the ignition item, chosen from three lists – tools (flint and steel),
  liquids (every fluid bucket, other mods' fluids included) and items (ender eye and a few special items, EIGENER
  VORSCHLAG); method follows the item (fire / liquid / item); off = automatic. The server accepts only these items.
- Blueprints: "Place blueprint" closes the designer, the design follows the cursor as a see-through preview (frame and
  surface); right-click confirms, left-click cancels. The blueprint is placed at the confirmed spot (within 64 blocks of
  its control block, not over it; the control block stays and keeps progress/finish/cancel). After placing, only the
  missing frame blocks are shown – see-through, light-blue tinted blocks with their texture, drawn by the client
  (`LevelRenderEvents.COLLECT_SUBMITS`, custom translucent geometry); the server sends the missing blocks per dimension.
  The block display holograms of the first version are gone (old ones are removed when they load).
- Name tags: no background box (it hid the translucent portal), only a text shadow. "Only when aimed at" now shows the
  tag at the normal place above the portal's middle (a client-only text display), not under the crosshair.
- Control block texture: vanilla obsidian with a dark round hole on every side (like the smoker's top), as an overlay.

### Blueprint control, looks and particles (owner 2026-12-12: "erstmal umsetzen")
- **Blueprint control:** the designer asks only "standing" or "lying" (no compass direction). "Place blueprint" starts
  the blueprint control with a small control window (top left): the design floats in front of the player; right-click
  places it, left-click turns it (standing: north–south / east–west; lying: the direction it reaches), looking up or down
  moves it higher or lower (never into the ground: it rises until its bottom frame cell is free), pressing the mouse
  wheel cancels. Using, attacking, picking, dropping, swapping, inventory and hotbar keys do nothing meanwhile; movement,
  Esc, F1, F3 and F5 keep working. "Build directly" builds standing across the control block's direction.
- **Control block:** disappears when its portal is finished (lit, automatic or "finish now"); with "build directly" it
  becomes part of the frame as before.
- **Name tags** hang in the middle of the portal (also "only when aimed at"), drawn through the portal surface; tags of
  the first version are moved there.
- **Ignition:** a bucket is only emptied, never poured out – also when it is used into the air while looking into the
  blueprint's portal area (up to 6 blocks); items are used up in survival.
- **Portal block look** (block-state property `portal_surface`): nether (default, coloured), water, lava, end portal –
  upright and lying. Own animated textures (water, lava, starfield). Only the look changes; travelling is unchanged.
- **Particles** (block-state property `portal_particle`): "automatic" follows the look (nether → portal, water →
  splash, lava → fire, end → smoke) or one of 16 vanilla particles chosen separately. The portal colour tints the
  particles (client mixin on `ParticleEngine.createParticle`, only while the portal spawns its particles).
- Both are set in the portal designer (row "Frame" with the block look, row "Particles") and the designer for new
  portals (blueprints keep them, field `style`); free like every edit. A portal built at the destination takes the look
  and particles of the portal the traveller came from.

### Blueprint blocks and preview (owner feedback 2026-12-12, second look)
- Blueprint blocks are drawn in full block size.
- With a block in hand, the blueprint under the crosshair lights up (white) when the block is its frame block and turns
  red when it is another block. Right-click sets the block exactly into the aimed blueprint cell, also in the air, in
  the blueprint's state (not turned by the view direction); a wrong block is set anyway. The server checks reach, the
  blueprint cell, a free cell and the block item; one item is used up in survival (`PlaceGhostBlockPayload`).
- Designer previews show colour, portal look and animated particles (the vanilla particle texture in the portal
  colour). The portal block states use variants again (multipart showed the wrong texture in previews).

### Designer UI rework (owner feedback 2026-12-12, third look)
- Both designers (Portal Stick and Portal Control Block) are 400 × 236: settings left in sections, a 3D preview right.
- **New portal:** Form (one button per form), standing/lying buttons, width/height sliders · Portal block (look buttons
  nether/water/lava/end + colour swatch) · Particles (particle button + own particle colour) · Frame & lighting (frame
  block button, lighting on/off, ignition item) · Name and frequency · Build directly / Place blueprint / Cancel.
- **Existing portal:** Portal block (look + colour) · Particles (particle + colour) · Frame & name tag (frame block in
  creative, name, apply, tag settings) · Destination (one button per mode, the mode's controls, "Now:" line) · Done.
- Colours and particles are picked in a grid that replaces the settings while open (selected entry framed in yellow).
- **Two colours:** portal block colour and particle colour ("like the portal" by default, or any of the 16 colours).
  Particle and particle colour are saved data per portal (`true_portals:particles`) sent to the players of the
  dimension – not block-state properties, which would multiply the portal block's states. Blueprints keep both.
- **3D preview:** frame blocks and portal surface with their real textures in a parallel view (each block face is one
  sprite under an affine 2D transform, sorted back to front), turning slowly (16 s per turn), zoom with the mouse wheel
  or − / +, particles in their colour. The blinking control block is gone.
- Blueprint blocks: only the aimed-at block lights up (right block) or turns red (wrong block).

### Designer compact (owner feedback 2026-12-12, fourth look)
- Both designers 360 wide. Form, standing/lying, portal block look and destination mode are **one button each** – a
  click steps to the next value ("Form: Heart", "Block: Water", "Destination: Network"); size by sliders.
- No "automatic" anywhere: a portal shows a concrete particle. Choosing a look sets its particle (nether → portal,
  water → splash, lava → fire, end → smoke), which can be changed afterwards.
- Particle colour is independent of the portal colour: "Original" (the particle's own colour) or one of the 15 dye
  colours. Changing the portal colour never changes the particles.
- **Every look can be coloured:** water, lava and end have own animated textures in all 15 dye colours (generated by
  `minecraft/mods/portals/tools/gen_surface_textures.py`); the "vanilla" colour is the natural look ("Purple" for the
  nether portal, "Original" for the others).
- Lighting button: "Light: on / off". The look button says "End" instead of "End portal".
- Preview particles are drawn bigger and on top of the portal so they are always visible.

### Portal view – feasibility test (owner 2026-12-12, EXPERIMENTAL)
- Goal of the test: can a portal show live what is behind its partner on 26.3, and at what cost? Decision about the
  full feature (other dimension, seamless travel, portals in portals, performance profiles) only after the owner's test.
- Scope: two portals with the **same frequency in the same dimension**; the nearest visible one within 48 blocks shows
  the other end. Off by default; key **J** switches it on/off (flips the setting); top left shows the time of the
  extra picture. With Sodium or Iris it stays off: both replace the renderer parts it uses (owner's test 2026-12-12 with
  Sodium + Iris + shader pack: black portal and a broken world). Needs an own compatibility layer like Immersive Portals has.
- How (compared with Immersive Portals 1.21.1, same principle, adapted to the 26.3 renderer): before the level picture,
  `GameRenderer.renderLevel` draws the level a second time into an own render target – camera shifted by the portal
  offset (state = copy of the main camera state with own position, frustum and projection), own section list for that
  frustum (own pick from the section grid around the other end; sections the player never saw are compiled by the view,
  2026-12-13), own global shader settings (camera position for terrain), no graph update in that pass, no hand. An oblique near plane (reversed depth) cuts away everything in front of the
  partner portal. The portal surface is then drawn with that picture in screen space (opaque, unlit).
- Direction (2026-12-13): the view camera keeps the player's place relative to the near portal (`ViewPlace`); between two
  upright portals with different axes it turns by a quarter, the same turn as travelling (`ExitTurn`), and the cutting
  plane is the near portal's plane carried over with that turn. Lying ↔ upright pairs get no turn (as when travelling):
  the view then looks in the player's own direction from the other end.
- Cost (2026-12-13): sections for the second picture are picked by the pyramid from the camera through the portal's
  opening (`ViewWindow`, like Immersive Portals' frustum culling), whole chunk columns first. Game test scene, portal 12
  blocks away: 84 → 10 sections. Tried and dropped: drawing the picture behind the portal block's own surface – that
  surface is so dense that hardly anything shows through; a lighter own film is an open owner decision.
- Steady picture (2026-12-13): `GameRenderer.renderLevel` multiplies view bobbing, hurt tilt and the nausea/portal
  warp into the projection. The main picture's finished projection is remembered to place the portal's picture on
  screen; the second picture's cut (oblique plane) is made in its finished projection (`PortalView.levelProjection`).
  The picture's pieces are finer close to the eye (16/8/4 per block) and drawn on the viewer's side only.
- Settings (owner 2026-12-13), category "Seeing through portals" in `PortalsConfig`, read on the client:
  `viewVeil` – one slider: 0–99 = how strongly the portal's own surface lies over the picture (0 = clear window), 100 =
  off, portals look and work like in vanilla (no picture, no seamless passage); default 50, so the feature is ON by
  default where it is supported (owner decision; key J switches between 100 and the last value). `viewDistance` 2–12
  chunks (default 12). `viewResolution` low/mid/high = the picture is drawn at a quarter/half/full of the screen's
  width and height and stretched (default high). `viewPlayers`, `viewMobs`, `viewEntities` (items, boats, arrows, ...),
  `viewEffects` (particles, rain, snow) – all on by default. `viewStats` shows the drawing time at the top left (off).
- What the picture shows besides blocks (2026-12-13): mobs, players and other entities are collected anew for the
  camera at the other end (`LevelExtractor.extractVisibleEntities` via invoker, filtered by the settings and by the
  portal's opening), so a mob behind the other portal is in the picture and does not pop up after walking through; the
  main picture's list is put back afterwards. Rain and snow are set up around that camera. Still only what the player
  himself sees: particles, block entities (chests, signs, banners).
- Seamless passage (owner 2026-12-13: "walking in must feel like walking on in the other place"; Immersive Portals
  does the same): for a player who sees through portals, an upright frequency pair in the same dimension is passed
  without a break. The client moves its own player before a picture is drawn, the moment the eye reaches the entry
  surface (`ViewPlace.TRIGGER` in front of the portal's middle, through the opening): position, last tick's position,
  view direction and speed are carried over (`PortalSeamless`, hook at `Camera.update` HEAD), then it sends
  `SeamlessTravelPayload`. The server (`Seamless`) checks the request (player has the feature on, link exists, both
  portals upright, its own idea of the player within 4 blocks of the portal, target loaded) and moves its player the
  same way with `snapTo` + `resetPosition` – no position packet, a correction would jerk the client back. The camera at
  the other end and the passage use the same step (entry surface → exit surface `ViewPlace.EXIT` behind the other
  portal's block, where the picture's cut lies), so the picture does not change. The client reports
  `SeamlessStatePayload(on, render distance)`; for such players `NetherPortalBlock.entityInside` is skipped at these
  portals on both sides (no waiting time, warp or normal teleport – also in survival), one chunk short of the client's
  own range so normal travel stays possible at the edge. After a passage the main picture's sections are filled in by
  hand for 60 pictures while the game works out its visible sections anew. Not seamless: lying portals, vehicles,
  other dimensions, clients without the picture (Sodium/Iris, setting off) – they travel as before.
- Range (owner decision 2026-12-13, option A): the client only holds the world inside the player's render distance, so
  the view switches on only while the other portal lies inside it minus 2 chunks (`ViewRange`); farther portals stay
  normal. Seeing over any distance (server loads and sends the area around the other end, client keeps a second copy,
  like Immersive Portals) is a separate package (option B), not decided yet.
- Known limits of the test: particles and block entities near the other end only if the player also sees them; one portal per frame; same dimension only.

### TP5a / TP6a – destinations and network (owner 2026-12-12: "build as recommended")
The designer's row "Destination" (◀ ▶) chooses **Standard** (overworld ↔ nether, same colour, Smart Return, fixed links),
**Frequency** (TP8b), **Coordinates** (TP5a: a fixed place – dimension, x/y/z, view direction, "Use my position" as in
Wormhole – without a counterpart portal, any dimension) or **Network (hub)** (TP6a). A place or network beats a
frequency, which beats the standard; setting one removes the other. SavedData `true_portals:destinations`.
Coordinates (also as hub targets) need creative mode – in survival they would be a free teleport anywhere (development
decision, noted for the owner); named portals as hub targets work in survival.
**Hub (owner decisions A and B):** the target list is put together by hand in the designer (named portals from a list
the server sends, coordinates in creative; ▲ ▼ to sort, ✕ to remove; at most 32). A hub takes nobody by itself: a player
who stands in it until vanilla would travel gets the selection screen "Where to?" (again at most every 100 ticks) and
picks a target; the server checks that he stands at that hub and teleports him (inside an upright target portal, beside
a lying one). Private/public and owners come with the permissions later.

## 8. Later features (owner concept additions 2026-12-11, from his screenshots)
Planned, not built. Order and details are decided per package with the owner; each package is presented step by step.

### 8.1 Blocks and items – as few as possible
- **Universal Portal Block** (optional): one placeholder/inside block for block-bound custom portals. No block variant per
  colour, dimension or portal type – its properties come from the portal instance. Used only where a block is really
  needed, not to fill every portal surface.
- **Portal Stick / Portal Wand**: one tool to create, link, select, move, copy and edit portals (alternatively a vanilla
  stick with a server-side mark).
- No frame blocks, energy cells or 16 portal blocks for colours. Exception (owner 2026-12-12): one **Portal Control Block**
  to open the designer for a new portal (TP8f).
- Config: registered blocks and items are never removed from the registry at run time; switched-off content gets its
  recipes, creative-tab entries and use disabled. A registry-free server mode (vanilla clients without the mod) has to
  be supported separately.
- Consequence for what is built: the lying nether portal is a block of its own (TP3b, the vanilla portal turned flat);
  colours are a block-state property of both portal blocks (TP4b), so no Universal Portal Block is needed for them.

### 8.2 Link modes (concept section 5, "True Linking – the heart of the mod")
| Mode | Meaning | State |
|---|---|---|
| Vanilla | original search | built (default) |
| Smart Return | remembers where an entity came from | built (TP1) |
| Fixed Pair | permanent two-way link | built (TP2) |
| Same Colour | a portal leads only to portals of its colour | built (2026-12-12) |
| Frequency | 4-digit code pairs two portals anywhere | built (TP8b) |
| One Way | travel in one direction only | later |
| Position Target | target coordinates without a partner portal | built (TP5a) |
| Dimension Target | target dimension with automatic search | TP4 (portal types) |
| Network / Hub | one main portal, several selectable targets | built (TP6a) |
| Return Portal | back to the portal used last | later |
| Conditional | target depends on player, item or rule | later (TP7) |
| Random Target | random target from an allowed set | later |

### 8.3 Editor (concept 8.1/8.2)
- Opened by clicking a portal with the Portal Stick; edits the existing portal. **Basic mode** (a normal player builds a
  blue portal without 200 settings) and **Advanced mode** (admins get every supported property).
- Mock-up: live preview with portal size (e.g. 4 × 6 blocks), nametag, blueprint switch, tabs General / Shape / Style /
  Link / Rules; e.g. access (public), teleport delay (80 ticks), allow mob travel, preserve momentum; buttons "Preview
  Blueprint" and "Export Preset". The real editor shows real 3D portals, block frames and, if enabled, the target
  dimension.
- Categories: General (name, ID, description, type, owner, status) · Geometry (form, width, height, rotation,
  position) · Frame (materials, frame rules, destructibility) · Linking (target, dimension, network, return) ·
  Appearance (surface, colour, texture, transparency) · Effects (particles, sound, animation, light) · Nametag (font,
  position, icon, look) · Behavior (cooldown, waiting time, speed) · Activation (items, redstone, fire, conditions) ·
  Permissions (players, teams, claims) · Entities (mobs, items, vehicles, projectiles) · Performance (render distance,
  chunk loading, quality) · Advanced (scaling, gravity, collision) · Diagnostics (link state, problems, repairs).

### 8.4 Blueprints (concept 8.3 – to be developed extensively)
1. Select an area: click an existing frame or set anchor points with the Portal Stick.
2. Place a hologram: client-side transparent preview in the world, no blocks set yet.
3. Edit live: position, size, rotation, colour and form, optionally with axis gizmos (like Blender or WorldEdit tools).
4. Confirm and activate: the server checks rights, placement, target, material costs and performance limits, then
   creates the portal.
Blueprints can be saved, exported and reused (design once, place at twenty spots); undo and redo are essential.

### 8.5 Appearance system (concept 9.1/9.2)
- Appearance is independent of the teleport logic: a red portal behaves exactly like a purple one.
- Surface presets: Vanilla, Immersive, End/Cosmic, Glass, Energy, Void, Flame, Solid, Invisible; more via resource packs.
- Full visual configuration: colour (RGB, HEX, vanilla dyes, gradients), texture (vanilla, resource-pack texture),
  transparency, animation (speed, direction, intensity), particles (type, amount, size, colour, speed), particle
  distribution (inside, frame, exit or entry), glow (colour, intensity), lighting (real block light level where
  supported), border (colour, thickness, texture, animation), ambient sound (sound id, volume, pitch, range), activation
  effect (opening animation and sound), teleport effect (screen transition, particles, sound), deactivation effect
  (closing animation), distortion (strength), nametag (visibility and full design).
- Visual glow and real block light are separate features, so visual changes never cause needless light-engine updates.

### 8.6 Nametag system (concept 9.3)
Title, subtitle, icons, Minecraft item icons, multi-line text, text colour, background colour, scale, alignment,
shadow, custom height, maximum view distance. Dynamic values: `{portal_name}`, `{destination_name}`, `{dimension}`,
`{owner}`, `{status}`, `{distance}`, `{online_players}`. Visible always, only when looked at, or only for permitted
players. Example: "NETHER GATEWAY – Spawn Hub • Public Portal".

### 8.7 Server admin features (concept 12)
True Portals can replace typical portal and warp plugins for travel within one server.
**Global Portal Manager:** totals (portals, active, issues) and a list of all registered portals with name, dimension
route (e.g. Overworld → Nether), position, owner, status (active, missing target …), target, portal type and optional
usage statistics. Admins can edit, deactivate, rename, repair, teleport to, export and group portals remotely.

### 8.8 Feature presets (concept 17.1 – user profiles)
Instead of a huge config on first start: presets Vanilla Fixes Only (default), Vanilla+ Survival, Server Administration,
Immersive Experience, Creative Builder, Everything Enabled. Each shows which feature groups it switches on: Portal
Fixes, Smart Linking, Custom Shapes, Custom Portals, Appearance, Editor, Portal Networks, Permissions & Rules, Immersive
View, Seamless Travel, Mirrors, Advanced World Systems. Button "Export Feature Preset".

### 8.9 Performance profiles for immersive features (concept 11.2)
Presets Server Optimized, Low, Balanced (default), High, Ultra with remote chunk radius, recursive layers, live views per
frame, extra chunk budget per player and immersive view quality (adaptive). Suggested values (Balanced: radius 4,
1 layer, 4 views, 256 chunks) are not validated by benchmarks yet. The server enforces its own hard limits regardless of
client settings – one player on Ultra must not load hundreds of target worlds.
