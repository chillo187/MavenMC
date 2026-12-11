# True Portals – status
_Owned by the True Portals chat. Only that chat edits this file._

**Current (2026-12-11):** TP1 (Smart Return, piglin switch) checked by the owner. TP2 built: fixed links (setting,
off by default, for players, mobs and items); admin commands removed again (owner 2026-12-11: editing comes later as an item with a GUI). TP3a built (free upright portal shapes, off by default). TP3b built and reworked (lying portals: vanilla's nether portal block 1:1 but lying, setting off by default, no restart). TP4a built (portal types from datapacks loaded and checked). Owner checks visually later, collected. Shared mixin targets:
`NetherPortalBlock.getExitPortal`, `NetherPortalBlock.randomTick`, `NetherPortalBlock.updateShape`, `BaseFireBlock.onPlace`, `PoiTypes.forState/hasPoi`.

Not covered by automated tests: the piglin switch beyond the mixin applying (spawning is random); checked visually.

Reference files the owner sent (not in the repo): Custom Nether Portals 3.0.0 (NeoForge 26.1.2), Nether Portal
Configurator 0.1 (1.20.1), Tempad With Shaders 1.0.0 (1.20.1), Warp Portals 1.4.0. GitHub references are read from their
public repositories.

## Requests to other chats
- (none)

## History
- 2026-12-11: chat started; P0 analysis and spec draft; owner approved all recommendations; TP1 built and checked by the owner; TP2 built (fixed links off by default, for everything); commands removed on the owner's request; owner checks later in one go; TP3a and TP3b built.
