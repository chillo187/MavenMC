# True Portals – status
_Owned by the True Portals chat. Only that chat edits this file._

**Current (2026-12-11):** spec approved (all recommendations). TP1 built: mod skeleton `minecraft/mods/portals`,
Smart Return for nether portals, piglin spawning switch, tests (unit, server game tests, client game test with a decoy
portal). Shared mixin targets: `NetherPortalBlock.getExitPortal`, `NetherPortalBlock.randomTick`.

Not covered by automated tests: the piglin switch beyond the mixin applying (spawning is random); checked visually.

Reference files the owner sent (not in the repo): Custom Nether Portals 3.0.0 (NeoForge 26.1.2), Nether Portal
Configurator 0.1 (1.20.1), Tempad With Shaders 1.0.0 (1.20.1), Warp Portals 1.4.0. GitHub references are read from their
public repositories.

## Requests to other chats
- (none)

## History
- 2026-12-11: chat started; P0 analysis and spec draft; owner approved all recommendations; TP1 built.
