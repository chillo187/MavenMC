# Development Standards

## Language
- Code, identifiers, files, commits, technical docs: English.
- Owner communication: German.

## Naming
- Display names: "True <Name>", e.g. True Combat, True Core (ADR-0009).
- Mod IDs: prefix `true_`, lowercase, e.g. `true_core`, `true_testmod`, `true_combat` (ADR-0009).
  Mod IDs are permanent after the first public release (worlds store items/blocks by ID).
- Java package root: `net.mavenmc.<module>` (ADR-0009); `true` cannot appear in package names (Java keyword).
- Resource namespaces equal the mod ID.

## Java
- Java 25 toolchain via Gradle toolchains (never rely on whatever JDK is on PATH).
- Mojang official names everywhere (Minecraft 26.1+ is unobfuscated).
- Prefer Fabric API events/registries over Mixins. A Mixin needs a comment explaining why no API exists.
  Mixins: narrow targets, no `@Overwrite`, prefer `@Inject`/`@WrapOperation` (MixinExtras ships with Fabric Loader).
- No static mutable global state outside registries. No blocking I/O on the server/render thread.
- Nullability: annotate public API (`@Nullable`), validate inputs at module boundaries.
- Logging via SLF4J logger per mod; no `System.out`.

## Module boundaries
- `core` contains only what at least two mods need **today** (no speculative abstractions).
- No circular dependencies; mod-to-mod integration only optional (see ARCHITECTURE).
- Client code only in the `client` source set.

## Git
- Default branch `main`, always buildable. Work on `feature/*`, `fix/*`, `docs/*` branches.
- Conventional Commits: `feat(core): …`, `fix(testmod): …`, `docs: …`, `build: …`, `chore: …`.
- Pull requests with CI green before merge; squash merge.
- No force-push to `main`. No secrets in history (if leaked: rotate, then clean).

## Versioning
- Each mod is versioned independently with SemVer: `MAJOR.MINOR.PATCH+mc<version>`
  e.g. `1.2.0+mc26.3`.
- MAJOR: breaking change to saves, config format, network protocol or public API.
- Release channels: `alpha`, `beta`, `release`.
- Every release has a changelog entry (Keep a Changelog format).

## Documentation
- Decisions → ADR. Public API → Javadoc. Each mod has its own `README.md`.

## Code review checklist
- Correct side (client/server)? Server validates input? Thread-safe?
- Tests added/updated? Performance impact measured if hot path?
- Docs/changelog updated?
