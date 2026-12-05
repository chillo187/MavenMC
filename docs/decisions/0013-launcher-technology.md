# ADR-0013: Launcher technology – Tauri 2 + React + TypeScript

- **Status:** Accepted
- **Date:** 2026-12-03
- **Deciders:** Development (technical decision); owner approved Phase 4

## Context
Phase 4 needs a desktop launcher (Windows first) that downloads and verifies files, manages instances,
signs in with Microsoft and starts a Java process. TECH_STACK.md proposed Tauri and asked for a review against
Electron before Phase 4. The approved UI concept is a web-style dark UI.

## Options
1. **Tauri 2 (Rust core, system WebView2) + React/TypeScript** – small installer and low memory (no bundled
   Chromium); Rust core is a good fit for downloads, hashing, archive handling and spawning the JVM; strict
   permission model (capabilities) between UI and core; stable since 2.0 (2024), actively maintained (2.x).
   Cons: two languages (Rust + TS); WebView differences between OSes.
2. **Electron + React/TypeScript** – one language, very mature. Cons: ~100+ MB installer, high memory,
   larger attack surface (Node in the app); weaker fit for a lightweight launcher.
3. **JavaFX/Kotlin** – same language as the mods. Cons: dated UI tooling, harder to match the design,
   own runtime to ship.

## Decision
Option 1. The UI is plain React + TypeScript (no heavy UI framework); all file system, network, credential
and process work happens in the Rust core behind narrowly scoped Tauri commands. The catalog verification
logic follows `backend/distribution/src` (same format, same checks) and is tested against bundles produced
by the Phase 3 tooling. Versions are pinned in `launcher/` (Cargo.lock, package-lock.json); every
dependency is justified in the PR that adds it.

## Consequences
- CI gets a launcher job (Rust + Node): unit tests on Linux, Windows installer build on a Windows runner.
- The owner needs no development tools; he installs the CI-built installer.
- Credential storage uses the OS store (Windows Credential Manager) via a vetted crate.
- Follow-ups: code signing and self-update before a public release (owner decisions).
