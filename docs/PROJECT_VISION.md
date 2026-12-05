# Project Vision

## Mission
Build a professional, free Minecraft modding ecosystem on top of the original
Minecraft: Java Edition and Fabric – high-quality mods, a curated launcher experience,
a community modpack platform and, long-term, official multiplayer servers.

## Core principles
1. **Original game, established infrastructure.** We use Minecraft Java Edition, Fabric Loader,
   Fabric API and official Microsoft authentication. We do not fork or replace them.
2. **Free mods, forever.** Every publicly downloadable mod and modpack is free.
3. **Independent but combinable mods.** Each mod is installable on its own; mods integrate
   through optional, declared integration points.
4. **Quality over quantity.** Performance, stability and maintainability come first.
5. **Closed catalog.** The launcher and community platform only reference officially
   published MavenMC mods. Users never upload executable code.
6. **Compliance.** Minecraft EULA and Usage Guidelines are hard constraints.

## Components

### MavenMC Studio (mods)
Own gameplay mods. Candidate categories: Combat, Bosses, World Generation, Exploration,
Dungeons, RPG, Magic, Technology, Survival, Building, Decoration, Utilities, Quality of Life.

### MavenMC Launcher
Desktop app (comparable to CurseForge/Modrinth app, catalog limited to our mods):
catalog with categories/search, detail pages (screenshots, descriptions, changelogs),
cart-like selection, modpack builder, dependency resolution, compatibility checks,
Minecraft/Fabric version management, isolated instances, install/update, backups and
rollbacks, library of installed packs, official Microsoft login, ownership check, launching
the original game. Single mods remain downloadable without the launcher.

### Official Modpacks
Curated and tested packs built from our catalog.

### Community Platform
Users create, describe and publish modpacks; others discover, rate, favorite, install and fork
them. A community pack = **versioned manifest + bounded configuration + references to
official mod versions**. No user-uploaded binaries.

### Admin Dashboard
Internal portal: releases, JAR uploads, versioning, dependencies, compatibility data,
categories, screenshots, changelogs, release channels, official packs, moderation,
download statistics, server management.

### Multiplayer Platform
1. **Dungeon Defense** – instanced co-op action RPG (waves, defenses, bosses, classes, loot, progression).
2. **MMORPG** – persistent world (quests, classes, professions, guilds, dungeons, economy).

Servers run fixed, server-controlled modpack versions.

### Monetization
Only an EULA-/Usage-Guidelines-compliant **cosmetic** shop on our official servers.
No paid downloads, no pay-to-win.

## Non-goals
- Own game engine, mod loader or Minecraft fork.
- Hosting third-party mods in the catalog.
- Allowing user-uploaded executable files.
- Cracked/offline-mode account support.
