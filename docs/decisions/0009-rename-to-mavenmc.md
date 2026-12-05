# ADR-0009: Rename project to MavenMC, mod prefix "True"

- **Status:** Accepted (owner decision 2026-12-02) – supersedes the naming parts of ADR-0005
- **Date:** 2026-12-02

## Context
The owner replaced the working title ModShopMC/MSMC with the brand **MavenMC** ("Your Minecraft. Your way.")
and wants every mod to carry the prefix **"True"** (True Combat, True Dodge, True Backpacks, True Core …).
No mod has been released yet, so identifiers can still change without migrations.

## Decision
| Item | Value |
|------|-------|
| Project, launcher, organisation name | MavenMC |
| Mod display names | "True <Name>", e.g. True Core, True Combat |
| Mod IDs / resource namespaces | `true_<name>`, e.g. `true_core`, `true_combat` |
| Java package root | `net.mavenmc.<module>` (e.g. `net.mavenmc.combat`) |
| Convention plugin | `mavenmc.fabric-mod` |
| Core main class | `net.mavenmc.core.TrueCore` |
| Repository | `chillo187/MavenMC` (renamed from ModShopMC by the owner) |

`true` is a reserved literal in Java and cannot be part of a package name, therefore packages use the
project name and only mod IDs/display names use the "True" prefix.

## Consequences
- All code, resources, generated data and docs were renamed in one change before any release.
- Historic ADRs 0001–0008 and the 2026-12-02 benchmark record keep the old names as written then.
- Domain `mavenmc.net` is only used as package root; registering a domain is an owner decision before release.
- Mod IDs remain permanent after the first public release (ADR-0005 rule still applies).
