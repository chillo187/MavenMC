# ADR-0019: True settings screen in True Core, Mod Menu entrypoint (compile-only)

- **Status:** Accepted
- **Date:** 2026-12-11
- **Deciders:** Development (Claude); owner approved the plan ("1-3 umsetzen", variant b) on 2026-12-11

## Context
Players who use the original Mod Menu (TerraformersMC, MIT) instead of True ModMenu could not reach the settings of
any True mod: no True mod registered Mod Menu's `modmenu` entrypoint, and the unified True settings screen lived in
True ModMenu, so without it there was no screen to open at all.

## Options
1. **Every mod registers its own `modmenu` entrypoint** – one small class per mod; touches every mod chat's folder.
2. **One entrypoint in True Core** that returns `getProvidedConfigScreenFactories()` for all registered True configs –
   no change in the mod folders. Mod Menu reads provided factories lazily (when it looks up a config screen), so a
   live view of `TrueConfigs` also covers mods that register their settings in their client initializer.
3. **Make True ModMenu a hard dependency** of every mod – forces our mod list on everybody.

## Decision
Option 2. The settings screen (`TrueSettingsScreen`, `SettingsList`, `SettingTexts`, its texts) moves to True Core
(client source set) – it is needed by more than one mod today (True ModMenu, Mod Menu integration, True HealthBar).
True Core declares the `modmenu` entrypoint `net.mavenmc.core.client.compat.ModMenuSettings`, compiled against Mod
Menu's API as `clientCompileOnly` (Modrinth maven, version pinned in `minecraft/gradle.properties`); nothing is
bundled and nothing changes for players without Mod Menu (the entrypoint is only loaded by Mod Menu).
When Mod Menu is installed, True ModMenu adds no Mods buttons (owner decision 2026-12-11, variant b). **Superseded by
ADR-0020:** the owner meant the opposite – True ModMenu takes Mod Menu's place.

## Consequences
- True Core 0.4.0, True ModMenu 0.2.0 (requires Core 0.4.0). The old class
  `net.mavenmc.modmenu.client.settings.TrueSettingsScreen` stays as a facade for reflective callers.
- Settings texts use the keys `true_core.settings.*` (moved from `true_modmenu.settings.*`).
- CI runs the True ModMenu client game test a second time with `-PwithModMenu` (Mod Menu + its required Text
  Placeholder API) and checks that Mod Menu opens the True settings of every True mod and that True ModMenu's
  buttons are absent.
- ADR-0010 (reading third-party Mod Menu factories by reflection) stays valid.
