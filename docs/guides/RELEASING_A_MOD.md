# Releasing a mod (interim process until the distribution backend exists)

The distribution backend and launcher (Phases 3–4) will automate releases. Until then releases are
**internal builds only** – nothing is published publicly without the owner's approval.

## 1. Prepare
1. All work for the release is merged into `main` and CI is green.
2. Update `mod_version` in `minecraft/mods/<name>/gradle.properties` (SemVer, see
   `docs/DEVELOPMENT_STANDARDS.md`): breaking change to saves/config/protocol → MAJOR, features → MINOR,
   fixes → PATCH. The jar version becomes `<mod_version>+mc<minecraft_version>`.
3. If `true_core` changed, release a new core version first; mods declare `"true_core": ">=x.y.z"`.
4. Add a changelog entry (`minecraft/mods/<name>/CHANGELOG.md`, Keep a Changelog format).

## 2. Build
`./gradlew :mods:<name>:build` produces `build/libs/true_<name>-<version>.jar` (includes `true_core`
via jar-in-jar). The `-sources.jar` is for internal debugging only and is never distributed.

## 3. Verify
- Game tests and unit tests green (part of `build`).
- Manual check on a fresh client and a dedicated server with only Fabric API + the jar.
- Check the jar: `META-INF/jars/true_core-*.jar` is present, no `.cache` files.

### Release check (since 2026-12-10)
Workflow "Release check" (`.github/workflows/release-check.yml`, branches `release-check/**` or started by hand with a
list of mods): builds the jars and starts them in a normal Minecraft (`minecraft/releasecheck`, Loom production run)
three times – with Fabric API only, with Sodium and Iris, and with an active shader pack. Screenshots and logs are
kept as artifact `release-check`, the tested jars as artifact `release-jars`. Only these jars are handed out.

### CurseForge beta (owner decision 2026-12-10)
True Perspective and True ModMenu (2026-12-19 also True HealthBar): the owner uploads them himself as **beta**. Page texts and 400 × 400 logos are in
`docs/curseforge/`; every page follows the binding template `docs/curseforge/TEMPLATE.md`. Mod ids are permanent from then on.

## 4. Tag and store
- Git tag `true_<name>-v<mod_version>+mc<minecraft_version>` on the release commit, e.g.
  `git tag true_modmenu-v0.1.0+mc26.3 && git push origin true_modmenu-v0.1.0+mc26.3`, or start the
  workflow "Release (internal)" manually with that tag name (it creates the tag on the built commit).
- The workflow `.github/workflows/release.yml` builds and tests the mod, checks the jar and stores it in a
  **pre-release** of the private repository (visible only to repository members) until the owner
  decides where public downloads are hosted (Phase 3).

## 5. After release
- Update `docs/PROJECT_STATUS.md`.
- Mod ids, registry names, config keys and network message ids of a released mod are permanent;
  changes require migrations (ADR-0005, COMPATIBILITY_POLICY).
