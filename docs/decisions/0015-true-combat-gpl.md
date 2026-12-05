# ADR-0015: True Combat under GPL-3.0 (open source)

- **Status:** Accepted
- **Date:** 2026-12-04
- **Deciders:** owner

## Context
The owner wants Epic Fight's combat feel (stances, combos, living motions) in True Combat. Epic Fight's **code**
is GPL-3.0; its **assets** (animations, armatures, meshes – `LICENSE-ASSETS`) are "All rights reserved".
ADR-0005 made all MavenMC code proprietary. The owner clarified on 2026-12-04 that the MavenMC mods are meant to
be public; the private repository is only for undisturbed development.

## Decision
True Combat is licensed **GPL-3.0-or-later** so Epic Fight code may be ported to Fabric 26.3. Ported files keep
their original copyright and licence notices and are marked as modified. The source of every released True
Combat build is published (at the latest with the first public release). True Core stays a separate mod
(jar-in-jar, ADR-0006); its licence is unchanged by this ADR.

Epic Fight **assets** are not covered by the GPL: they are used only with written permission of the Epic Fight
team (request sent by the owner) or not at all.

## Consequences
- `minecraft/mods/combat/LICENSE` (GPL-3.0 text) and `"license": "GPL-3.0-or-later"` in `fabric.mod.json`.
- ADR-0005 still applies to the other mods; CLAUDE.md notes the exception.
- Mixamo pipeline dropped (owner, 2026-12-04).
