# ADR-0017: True Combat hit detection and root motion from recorded Epic Fight swings

- **Status:** Accepted
- **Date:** 2026-12-05
- **Deciders:** development (technical decision; owner asked for Epic Fight-accurate hits)

## Context
Phase C2 replaces the cone hit test with Epic Fight's hit detection: an oriented box (collider) on the weapon joint
is swept along the swing during each hit window. Epic Fight evaluates its armature on the server every tick. True
Combat plays the animations with PAL on the client only (converted to the vanilla model); the server has no
skeleton. Epic Fight also moves the entity along the animation (root motion: the step into a slash, the lunge of a
dash attack).

## Options
1. Port Epic Fight's armature and animation runtime to the server – exact, but a large second animation system
   only for hit detection.
2. Record the needed joints per frame when converting the animations (`tools/epicfight/ef_to_pal.py`) and ship them
   as data: weapon joints, torso, right shoulder (rotation + origin) and the root motion – small, exact for the
   recorded animations, no runtime skeleton.
3. Keep cones/boxes in front of the player – simple, but not what the owner asked for.

## Decision
Option 2. The converter writes `true_combat/swings/epicfight.json` (40 frames per second, the player's frame:
x left, y up, z forward). The server builds Epic Fight's colliders from it (`ObbMath`, separating axis test) and
sweeps them with Epic Fight's sample count; the client applies the root motion to its own player, the server places
the hit boxes at the attack's start position plus the same root motion (the client's position arrives later).
Weapon types are generated from Epic Fight's timings, colliders and max strikes (`tools/epicfight/weapon_types.py`).
Animations without swing data (data packs) fall back to the cone test.

## Consequences
- Hits match the animation the player sees; multi-target and durability per target come for free.
- New animations need swing data (regenerate with `tools/epicfight/regen.sh`); about 0.7 MB in the jar.
- Two accessor mixins (attack strength, hurt cooldown) and one injection (no vanilla sweep on combo hits), each
  justified in its class.
