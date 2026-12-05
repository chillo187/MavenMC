# ADR-0018: True Backpacks uses Trinkets Updated for the back slot (bundled)

- **Status:** Accepted
- **Date:** 2026-12-05
- **Deciders:** development (owner decision 2026-12-05: back slot "via Curios / Trinkets", standard Trinkets popup
  on the chestplate slot; ring/necklace/head slots later in True Accessories)

## Context
True Backpacks needs an extra equipment slot "back" next to the chestplate, shown the way Trinkets shows it.
Curios has no Fabric version (discontinued); Accessories needs owo-lib and has a custom licence.

## Decision
**Trinkets Updated** (Patbox fork of Trinkets, MIT, Fabric + NeoForge, build `4.2.1+26.3`, Modrinth version id
`lVR1OKgV`, `trinkets_version` in `minecraft/gradle.properties`). True Backpacks enables the default slot
`chest/back` for players (`data/trinkets/entities/true_backpacks.json`), puts its backpacks into the tag
`trinkets:chest/back` and renders the worn backpack with a data-driven Trinkets render definition
(`assets/true_backpacks/trinkets/backpack.json`). The library is **bundled** (jar-in-jar, MIT allows it) so
players install one jar and the launcher needs no companion entry; if a player also installs Trinkets, Fabric
Loader keeps the newest version. True Accessories will use the same library and slot groups.

## Consequences
- True Backpacks depends on Trinkets Updated; a Minecraft update needs a Trinkets build first.
- Licence notice in `docs/THIRD_PARTY_NOTICES.md`.
