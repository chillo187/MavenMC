# True Portals – status
_Owned by the True Portals chat. Only that chat edits this file._

**Current (2026-12-11):** TP1 (Smart Return, piglin switch) checked by the owner. TP2 built: fixed links (setting,
off by default, for players, mobs and items); admin commands removed again (owner 2026-12-11: editing comes later as an item with a GUI). TP3a built (free upright portal shapes, off by default). TP3b built and reworked (lying portals: vanilla's nether portal block 1:1 but lying, setting off by default, no restart). TP4a built (portal types from datapacks loaded and checked). TP4b built (portal colours with dyes; coloured particles, portal screen effect and loading screen). Owner rule 2026-12-11: only obsidian frames make portals in the game world; setting "Frame blocks" and the datapack ignition removed, TP4c/TP4d dropped. TP8a built: Portal Stick (creative only) opens the portal editor (portal info, 16 colours free, link display). Colour = counterpart built (portals only lead to portals of their colour; recolouring a linked portal removes the link after a warning). TP8b built: frequency codes in the editor (pairs, any dimension, no teleport without counterpart). TP8c built: name tags (name, colour, range or aim only, name or destination). TP8d built: portal designer (preview, rows, frame change in creative, stick recipe). TP8e built: block list with creative categories. TP8f built: Portal Control Block + designer for new portals (form, orientation, size, build directly in creative). TP8g built: blueprints (hologram, building block by block, lighting, finish now, cancel; control block recipe). TP8h built: ignition per blueprint (fire, item, water, lava, automatic). TP5a/TP6a built: destination row (standard, frequency, coordinates, network hub with selection screen). Designer rework after the owner's first look built (readability, heart, preview, block/ignition lists, movable blueprint preview with ghost blocks, name tag fixes, control block texture). Second round built: blueprint control (standing/lying, control window, turn/height/cancel keys), control block disappears with the finished portal, name tags in the portal's middle, buckets only emptied, portal block looks (nether, water, lava, end) and particle choice with colour. Third round built: full-size blueprint blocks, lit/red hover, right-click into the blueprint cell, previews with colour, look and particles. Fourth round built: designer UI rework with 3D preview, separate particle colour (particles now saved data), per-block blueprint hover. Fifth round built: compact designers, no automatic particles, independent particle colour, coloured water/lava/end looks, visible preview particles. Owner checked all visual tests on 2026-12-12. Portal view feasibility test built (experimental, same-dimension frequency pairs, key J, off with Sodium/Iris). Next: owner tests it and decides whether to continue. Owner checks visually later, collected. Shared mixin targets:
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
- 2026-12-12: the owner checked everything built so far (items 1–15: basics, tools, destinations, look and name tags) –
  works as intended. New items start again from 1.
1. Portal view (experiment): two portals in the same dimension, both with the same frequency (Portal Stick → Destination:
   Frequency). Looking at one shows live what is behind the other. Off by default, key J on/off, top left the extra time in ms; only without Sodium/Iris, so test with
   `.\gradlew.bat :mods:portals:runClient`;
   compare the FPS (F3) with on and off, also with several chunks render distance.
   Since 2026-12-13 (second fix) the whole window shows the other side, also from the side and when you never looked
   at the other end yourself. Option A (owner 2026-12-13): the view only switches on while the other portal lies within
   your render distance minus 2 chunks (render distance 12 → about 160 blocks); farther away the portal stays normal
   purple instead of a half picture.
   Third fix 2026-12-13 (the real cause of the half window): between portals that face different ways (one along x,
   one along z) the view now turns by a quarter like the player does when walking through. Test with exactly such a
   pair: the whole window shows the other side, and stepping left/right no longer switches a visible half.
   Cost (2026-12-13): only the world sections seen through the opening are drawn now – compare the FPS with J on/off
   once close in front of the portal and once from 10–15 blocks away.
   2026-12-13 (steady + veil + settings): walk and sprint while looking at the portal – the picture must stay fixed in
   the frame (before: it swayed with the view bobbing). Mod settings → "Seeing through portals": switch (same as key J),
   portal surface over the picture 0–100 % (default 25), view distance through portals 2–12 chunks.
   Seamless passage (2026-12-13): with J on, walk, sprint and jump through a frequency pair (upright portals) – no
   flash of what lies behind the portal, no warp, no waiting time (also in survival); you simply walk on at the other
   end. Also: turn around and walk straight back; walk in at an angle; pairs facing different ways.
   Since 2026-12-18 there is no key J any more and the default is off: switch it on in the mod settings by moving the
   slider "Portal surface over the picture" below 100 (wherever "key J" is written above, use the slider).
   Options (2026-12-13): slider "Portal surface over the picture" 0–99 and 100 = off;
   sharpness low/mid/high; switches for players, mobs, other things and effects in the picture (put a mob behind the
   other portal: it must be visible through the portal); "Show drawing time" for the ms display.
2. Travelling between two portals facing different ways (e.g. frequency or network hub): you come out facing the
   opening and walk on out of the portal, not into the frame.
