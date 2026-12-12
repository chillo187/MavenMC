# True Portals – status
_Owned by the True Portals chat. Only that chat edits this file._

**Current (2026-12-11):** TP1 (Smart Return, piglin switch) checked by the owner. TP2 built: fixed links (setting,
off by default, for players, mobs and items); admin commands removed again (owner 2026-12-11: editing comes later as an item with a GUI). TP3a built (free upright portal shapes, off by default). TP3b built and reworked (lying portals: vanilla's nether portal block 1:1 but lying, setting off by default, no restart). TP4a built (portal types from datapacks loaded and checked). TP4b built (portal colours with dyes; coloured particles, portal screen effect and loading screen). Owner rule 2026-12-11: only obsidian frames make portals in the game world; setting "Frame blocks" and the datapack ignition removed, TP4c/TP4d dropped. TP8a built: Portal Stick (creative only) opens the portal editor (portal info, 16 colours free, link display). Colour = counterpart built (portals only lead to portals of their colour; recolouring a linked portal removes the link after a warning). TP8b built: frequency codes in the editor (pairs, any dimension, no teleport without counterpart). TP8c built: name tags (name, colour, range or aim only, name or destination). TP8d built: portal designer (preview, rows, frame change in creative, stick recipe). TP8e built: block list with creative categories. TP8f built: Portal Control Block + designer for new portals (form, orientation, size, build directly in creative). TP8g built: blueprints (hologram, building block by block, lighting, finish now, cancel; control block recipe). TP8h built: ignition per blueprint (fire, item, water, lava, automatic). TP5a/TP6a built: destination row (standard, frequency, coordinates, network hub with selection screen). Designer rework after the owner's first look built (readability, heart, preview, block/ignition lists, movable blueprint preview with ghost blocks, name tag fixes, control block texture). Second round built: blueprint control (standing/lying, control window, turn/height/cancel keys), control block disappears with the finished portal, name tags in the portal's middle, buckets only emptied, portal block looks (nether, water, lava, end) and particle choice with colour. Third round built: full-size blueprint blocks, lit/red hover, right-click into the blueprint cell, previews with colour, look and particles. Fourth round built: designer UI rework with 3D preview, separate particle colour (particles now saved data), per-block blueprint hover. Fifth round built: compact designers, no automatic particles, independent particle colour, coloured water/lava/end looks, visible preview particles. Next: owner feedback. Owner checks visually later, collected. Shared mixin targets:
`NetherPortalBlock.getExitPortal`, `NetherPortalBlock.randomTick`, `NetherPortalBlock.updateShape`, `NetherPortalBlock.createBlockStateDefinition/getPortalDestination/animateTick` (animateTick HEAD is cancellable for own particles), `BaseFireBlock.onPlace`,
`PoiTypes.forState/hasPoi`; client: `Hud.extractPortalOverlay`, `LevelLoadingScreen.getNetherPortalSprite`, `PortalParticle.<init>`, `ParticleEngine.createParticle` (particle colour); SavedData `true_portals:particles`; `PortalForcer.findClosestPortalPosition` (colour filter); accessors `Display.setBillboardConstraints/setViewRange`, `TextDisplay.setText`.
The resource file `assets/minecraft/blockstates/nether_portal.json` is overridden (colour variants).

Not covered by automated tests: the piglin switch beyond the mixin applying (spawning is random); checked visually.

Reference files the owner sent (not in the repo): Custom Nether Portals 3.0.0 (NeoForge 26.1.2), Nether Portal
Configurator 0.1 (1.20.1), Tempad With Shaders 1.0.0 (1.20.1), Warp Portals 1.4.0, Portals: Relinked 1.3.4 (Fabric 26.4),
Colored Nether Portals 1.1 (Fabric 26.3). GitHub references are read from their
public repositories.

## Requests to other chats
- (none)

## History
- 2026-12-11: chat started; P0 analysis and spec draft; owner approved all recommendations; TP1 built and checked by the owner; TP2 built (fixed links off by default, for everything); commands removed on the owner's request; owner checks later in one go; TP3a and TP3b built; TP4a built; TP4b portal colours approved and built; obsidian-only rule, frame-block setting and ignition removed.

## Visual tests for the owner (collected, run together at the end)
The owner runs all visual tests in one go later (owner rule 2026-12-12: list them only at the end). Start:
`cd D:\MavenMC` → `git pull` → `cd D:\MavenMC\minecraft` → `.\gradlew.bat :mods:modmenu:runClient`.
1. Smart Return, piglin switch, boat/horse through a portal, fixed links (TP1/TP2).
2. Free shapes (obsidian arch/circle, crying obsidian does not open) and lying portals (TP3).
3. Colours with dye (particles, screen effect, loading screen, purple = original, dark colours), same colour = counterpart,
   warning on a linked portal (TP4b).
4. Portal Stick (creative tab and recipe) and designer: preview, colour arrows, frame change to glowstone (stays open,
   breaking a frame block closes it), block list tabs and search, name tag settings, frequency (pairs, "in use", no
   counterpart), name tags (floating, portal colour, only when aimed at, destination) (TP8a–TP8e).
5. Portal Control Block: designer arrows and preview, build arch/circle/lying directly, "space taken" in front of a wall,
   texture (TP8f).
6. Blueprints: place in survival, holograms, build the frame, light it, finish now in creative, cancel, control block
   recipe (TP8g).
8. Destinations: coordinates (creative, "use my position"), hub with named portals, "Where to?" screen when standing in
   the hub, sorting/removing targets (TP5a/TP6a).
7. Ignition: blueprint with item (ender eye used up), water/lava (bucket emptied), automatic (opens with the last block) (TP8h).
9. Blueprint control: designer offers only standing/lying; control window top left; right-click places, left-click
   turns, looking up/down moves it (not into the ground), mouse wheel click cancels; other keys blocked, Esc/F5 work.
   Control block disappears when the portal is finished; control block texture (no purple/black).
10. Name tag in the middle of the portal (also "only when aimed at"); bucket ignition (also clicking into the air) keeps
    the empty bucket and pours nothing; a diamond is used up.
11. Portal block look (nether, water, lava, end portal; standing and lying) and particles ("Auto" per look, 16 others),
    coloured particles with a portal colour; in the portal designer and in a new blueprint/direct build.
12. Blueprint blocks full size; with a block in hand the aimed blueprint lights up (right block) or turns red (wrong
    block); right-click sets the block exactly into the cell, also in the air; previews show colour, look and particles.
13. Designer rework: both designers with sections, form/look/mode buttons, size sliders, colour and particle grids,
    separate particle colour ("like the portal" default), 3D preview right (turning, mouse-wheel zoom, − / +, particles);
    only the aimed blueprint block lights up / turns red.
14. Compact designers: one stepping button each for form, standing/lying, block look, destination; "End"; no "Auto";
    particle colour independent of the portal colour ("Original" + 15 colours); water/lava/end portals coloured;
    particles visible in the 3D preview.
15. Polish: colour fields without button background; labels above name/frequency, frame, lighting and name tag; gear
    icon for the name tag settings; arm swing when setting a block into a blueprint.
