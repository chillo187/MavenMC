# ADR-0010: Mod Menu API compatibility via reflection

- **Status:** Accepted
- **Date:** 2026-12-02
- **Deciders:** Development (Claude); owner approved the side-by-side approach in the True ModMenu spec

## Context
True ModMenu should open the settings screens of third-party mods (spec F14). Most Fabric mods publish them
through the Mod Menu API (TerraformersMC Mod Menu, MIT): a `"modmenu"` entrypoint implementing
`com.terraformersmc.modmenu.api.ModMenuApi` with `getModConfigScreenFactory()` and
`getProvidedConfigScreenFactories()`, returning `ConfigScreenFactory` objects with `create(Screen parent)`.
Those entrypoint classes can only be loaded when the API interfaces are on the classpath. The original Mod
Menu may be installed side by side (owner decision).

## Options
1. **Compile against Mod Menu** (`compileOnly`) – type safe, but a build dependency on a third-party repo and
   still unusable without Mod Menu at runtime.
2. **Ship our own copy of the API interfaces** – works without Mod Menu, but the same classes would exist
   twice when Mod Menu is installed (class conflicts, undefined behaviour when Mod Menu's API grows).
3. **Reflection bridge** – no dependency, no copied classes; uses the API only when its interfaces are
   present at runtime (normally: Mod Menu installed).

## Decision
Option 3. `net.mavenmc.modmenu.compat.ModMenuApiBridge` loads the `"modmenu"` entrypoints with the real API
interface, calls the two factory methods through the interface and `create(parent)` through
`ConfigScreenFactory`. Rules (same as Mod Menu): only overridden `getModConfigScreenFactory()` counts; a mod's
own factory wins over factories other mods provide for it. Failing entrypoints or factories are logged and
skipped. The scan runs lazily on the first use of the mods screen and can be switched off with the
`modMenuApiSupport` setting (takes effect after a restart). True settings (`ManagedConfig`) always take
precedence over Mod Menu factories.

## Consequences
- No new dependency; True ModMenu works with and without Mod Menu.
- Without Mod Menu installed, third-party Mod Menu screens are not available (documented in the setting's
  tooltip). Revisit if players want True ModMenu as a full replacement.
- The bridge depends on method names of a public, stable API; covered by unit tests with stand-in interfaces.
