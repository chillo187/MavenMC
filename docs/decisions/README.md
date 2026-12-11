# Architecture Decision Records

Larger technical decisions are recorded here. Copy `0000-template.md`, use the next number,
never rewrite accepted ADRs – supersede them with a new one.

| ADR | Title | Status |
|-----|-------|--------|
| [0001](0001-use-adrs.md) | Use Architecture Decision Records | Accepted |
| [0002](0002-fabric-as-mod-loader.md) | Fabric as mod loader | Accepted (owner requirement) |
| [0003](0003-minecraft-target-version.md) | Minecraft target version 26.3 / Java 25 | Accepted |
| [0004](0004-monorepo-structure.md) | Monorepo with phase-based top-level folders | Accepted |
| [0005](0005-naming-license-hosting.md) | Mod ID prefix, package root, license, repository hosting | Naming superseded by 0009 |
| [0006](0006-core-distribution.md) | true_core as own mod, bundled via jar-in-jar | Accepted |
| [0007](0007-config-system.md) | Own minimal JSON + Codec config system in true_core | Accepted |
| [0008](0008-gradle-kotlin-dsl.md) | Gradle Kotlin DSL for build scripts | Accepted |
| [0009](0009-rename-to-mavenmc.md) | Rename project to MavenMC, mod prefix "True" | Accepted (supersedes naming in 0005) |
| [0010](0010-mod-menu-api-compatibility.md) | Mod Menu API compatibility via reflection | Accepted |
| [0011](0011-timber-world-data-and-mixins.md) | True Timber: placed-log tracking and its Mixins | Accepted |
| [0012](0012-static-distribution.md) | Static-first distribution, signed catalog, local first, own server later | Accepted |
| [0013](0013-launcher-technology.md) | Launcher technology: Tauri 2 + React + TypeScript | Accepted |
| [0014](0014-player-animation-library.md) | Player Animation Library (PAL, MIT) for True Combat animations, bundled | Accepted |
| [0015](0015-true-combat-gpl.md) | True Combat under GPL-3.0 to port Epic Fight code; Epic Fight assets only with permission | Accepted |
| [0016](0016-bendable-cuboids.md) | Bendable Cuboids for bending arms and legs | Accepted |
| [0017](0017-true-combat-swing-data.md) | True Combat hit detection and root motion from recorded Epic Fight swings | Accepted |
| [0018](0018-true-backpacks-trinkets.md) | True Backpacks: Trinkets Updated (MIT) for the back slot, bundled | Accepted |
| [0019](0019-settings-screen-in-core-mod-menu.md) | True settings screen in True Core; Mod Menu entrypoint (compile-only) | Accepted (button part superseded by 0020) |
| [0020](0020-true-modmenu-standalone.md) | True ModMenu without Mod Menu for every mod (bundled Mod Menu API); takes Mod Menu's place next to it | Accepted |
