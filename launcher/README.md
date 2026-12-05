# MavenMC Launcher (Phase 4)

Desktop launcher, Tauri 2 + React + TypeScript (ADR-0013, plan `docs/phases/PHASE_04.md`).

```
launcher/
  core/        Rust library with all logic (settings, catalog verification + download; later instances,
               game install) – unit tested, fixtures in core/tests/fixtures (test-only signing key)
  src-tauri/   Tauri app: window, commands (thin wrappers around core), installer config
  src/         React UI (German texts), design from the approved UI concept
  app-icon.png source for the generated icons (src-tauri/icons)
```

## Builds
- CI workflow **Launcher** (`.github/workflows/launcher.yml`): core tests + UI check on Linux, Windows installer
  as artifact `MavenMC-Launcher-Setup`.
- Dependency versions are pinned by `package-lock.json` and `Cargo.lock`. They are created/updated by the
  workflow **Launcher bootstrap** (dispatch with the feature branch; `upgrade: true` resolves newer versions).

## Local development (developers only)
Needs Node ≥ 22, Rust stable and the Tauri prerequisites (WebView2 on Windows).
```
npm ci
npx tauri dev
```
Settings are stored in the user's app config folder (`net.mavenmc.launcher/settings.json`); catalog copy,
instances and the shared game files (`game/`) in the app data folder.

The real game installation and start tests need network access (start test: a display, e.g. xvfb): `cargo test -p mavenmc-launcher-core --test game_install -- --ignored`.

## Trying an internal build (owner)
Actions → workflow **Launcher** → newest green run → artifact **MavenMC-Launcher-Setup** → unzip → run the
`*-setup.exe`. Windows shows "unknown publisher" (no code-signing certificate yet, owner decision 2026-12-03).
