# ADR-0016: Bendable Cuboids for bending arms and legs

- **Status:** Accepted
- **Date:** 2026-12-04
- **Deciders:** development (owner asked for bending limbs; owner check of the Epic Fight port showed it is needed)

## Context
The Epic Fight animations (ADR-0015) are made for a skeleton with elbows and knees. On the vanilla player model
(six rigid boxes) a straight limb cannot show a hand near the shoulder (greatsword on the shoulder) or a bent knee;
the owner saw arms sticking out and moving wildly. "Realistic bending limbs" is also on the owner's wish list.

## Options
1. **Own split limbs** – mixins that cut arms, legs, sleeves, pants and armour into two halves, own rendering of
   the held item at the lower half. Much rendering code to maintain per Minecraft version.
2. **Bendable Cuboids (ZigyTheBird, MIT)** – library from the PAL authors; bends player arms, legs, overlays and
   the held item in the middle, driven by PAL's `bend` keyframes. Build 2.1.0 for 26.3 (Fabric + NeoForge, Modrinth
   version id `DbUl93Sa`), client-side only, no dependencies.

## Decision
Option 2. The converter (`tools/epicfight/ef_to_pal.py`) writes `bend` keyframes: upper half along the Epic Fight
upper arm/thigh, lower half along forearm/shin. True Combat **recommends** the library (`fabric.mod.json`
`recommends`, not `depends`: it is client-only, a dedicated server must start without it) and does **not**
bundle it – the author asks not to, so players get its fixes through their launcher. Open item for the launcher
(phase 4): install it together with True Combat. In development it is on the runtime classpath (`bendable_cuboids_version`
in `minecraft/gradle.properties`).

## Consequences
- Without the library the animations still play, but limbs stay straight (upper half direction only).
- A new Minecraft version needs a Bendable Cuboids build (same authors as PAL, updated together so far).
