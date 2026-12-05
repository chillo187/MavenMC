# MavenMC

MavenMC is an independent Minecraft modding ecosystem built on top of the original
**Minecraft: Java Edition** and the **Fabric** modding toolchain.

We do **not** build our own game, mod loader or gameplay engine. We build high-quality,
free Fabric mods and – step by step – the tooling around them: a desktop launcher,
a distribution backend, a community modpack platform and official multiplayer servers.

> **Status:** Phase 1 – Mod Development Foundation (complete).
> See [docs/PROJECT_STATUS.md](docs/PROJECT_STATUS.md).

## Ecosystem at a glance

| Component            | Purpose                                                        | Phase |
|----------------------|----------------------------------------------------------------|-------|
| MavenMC Studio     | Our own gameplay mods (free, individually installable)         | 1–2   |
| Distribution Backend | Mod catalog, versions, dependencies, file delivery (API + CDN) | 3     |
| MavenMC Launcher   | Desktop app: mod catalog, modpack builder, instances, MS login | 4     |
| Community Platform   | User modpacks built from manifests referencing official mods   | 5     |
| Admin Dashboard      | Internal release & moderation portal                           | 3–5   |
| Multiplayer Platform | Dungeon Defense, later MMORPG, server-controlled modpacks      | 6–9   |

## Documentation

| Document | Content |
|----------|---------|
| [CLAUDE.md](CLAUDE.md) | Compact, permanent working rules for AI-assisted development |
| [docs/PROJECT_VISION.md](docs/PROJECT_VISION.md) | Vision, goals, non-goals |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | System architecture and repository structure |
| [docs/TECH_STACK.md](docs/TECH_STACK.md) | Technology choices and their status |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Phases 0–9 |
| [docs/DEVELOPMENT_STANDARDS.md](docs/DEVELOPMENT_STANDARDS.md) | Code, Git, versioning conventions |
| [docs/PERFORMANCE_STANDARDS.md](docs/PERFORMANCE_STANDARDS.md) | Performance budgets and measuring rules |
| [docs/SECURITY.md](docs/SECURITY.md) | Security principles and threat overview |
| [docs/COMPATIBILITY_POLICY.md](docs/COMPATIBILITY_POLICY.md) | Minecraft/Fabric/mod compatibility rules |
| [docs/TESTING_STRATEGY.md](docs/TESTING_STRATEGY.md) | Test levels and tooling |
| [docs/PROJECT_STATUS.md](docs/PROJECT_STATUS.md) | Current state, open decisions, environment |
| [docs/decisions/](docs/decisions/) | Architecture Decision Records (ADRs) |
| [docs/phases/PHASE_01.md](docs/phases/PHASE_01.md) | Phase 1 plan and completion report |
| [docs/guides/](docs/guides/) | How to create and release a mod |
| [docs/benchmarks/](docs/benchmarks/) | Performance measurements |

## Legal

MavenMC is not affiliated with Mojang Studios or Microsoft. "Minecraft" is a trademark
of Mojang Synergies AB. All distribution and monetization must comply with the
Minecraft EULA and the Minecraft Usage Guidelines.

## License

Proprietary – all rights reserved. The source code is private (ADR-0005).
Published mod files are free to download and use; redistribution rules will be defined before the first public release.
