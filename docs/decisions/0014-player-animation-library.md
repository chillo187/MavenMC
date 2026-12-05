# ADR-0014: Player Animation Library (PAL) for True Combat animations

- **Status:** Accepted
- **Date:** 2026-12-04
- **Deciders:** owner (combat system plan, decision 2), development

## Context
The True Combat combat system (`docs/specs/TRUE_COMBAT_SYSTEM_PLAN.md`) needs many keyframe animations of the
player (weapon combos, charged attacks, guard, parry, roll) in third and first person, layered so that other mods'
animations keep working, ideally authored in Blockbench. True Combat 0.1.0 has a minimal own layer (two mixins:
whole-body rotation and limb tucking) – enough for one roll, not for dozens of animations.

## Options
1. **Own animation layer** – no dependency; but keyframe format, interpolation, layering, bending, first person,
   Blockbench import and network sync would all have to be written and maintained by us.
2. **playerAnimator (KosmX, MIT)** – the library Better Combat uses; no longer maintained, the author recommends PAL.
3. **Player Animation Library "PAL" (ZigyTheBird, MIT)** – successor of playerAnimator, layered animations that do
   not conflict with other mods, Bedrock/Blockbench animation format, bendable limbs, a first-person add-on exists.
   Fabric + NeoForge build for 26.3 (1.2.10, 2026-11-28, Modrinth version id `caGZhbw9`), no further
   dependencies.

## Decision
Option 3. True Combat depends on PAL and **bundles it via jar-in-jar** (like True Core), so players install one
jar. Version pinned in `minecraft/gradle.properties` (`pal_version`, Modrinth Maven version id). The MIT licence
notice is kept in `docs/THIRD_PARTY_NOTICES.md` and in the bundled jar.

## Consequences
- Animations are our own Blockbench/Bedrock JSON files under `assets/true_combat/player_animations/`.
- A new Minecraft version needs a PAL build first (risk: library lags behind; fallback is option 1 for the
  features we use).
- The 0.1.0 roll animation moves to PAL in phase C1; the two 0.1.0 mixins are removed then.
- Exact PAL API classes are taken from the real jar (api-dump), not guessed.
