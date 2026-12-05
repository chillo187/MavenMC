# Architecture

Status: **Draft (Phase 0).** Only the mod layer is planned in detail; launcher, backend and
multiplayer are outlined and will get their own design documents in their phases.

## 1. System overview

```
                    ┌─────────────────────────┐
                    │      Admin Dashboard     │ (Phase 3+)
                    └────────────┬────────────┘
                                 │ publishes
┌──────────────┐   build   ┌─────▼──────────────────────┐    CDN    ┌──────────────────────┐
│ Mod monorepo │ ────────▶ │ Distribution Backend (API) │ ────────▶ │ MavenMC Launcher   │
│ (Gradle/     │  CI       │ PostgreSQL + Object Store  │  files    │ (Tauri + React)      │
│  Fabric)     │  artifacts└─────▲──────────────────────┘           │ MS auth → starts the │
└──────────────┘                 │ manifests                        │ original Minecraft   │
                                 │                                  └──────────────────────┘
                    ┌────────────┴────────────┐
                    │ Community Platform (web) │ (Phase 5)
                    └─────────────────────────┘
                    ┌─────────────────────────┐
                    │ Multiplayer servers      │ (Phase 6+) Fabric dedicated servers,
                    │ pinned pack versions     │ server-authoritative logic
                    └─────────────────────────┘
```

## 2. Mod layer (Phase 1–2)

### Module rules
- `core` – **minimal** shared library: logging helpers, config system, networking helpers,
  common utilities. No gameplay systems. Mods may depend on it; it depends on nothing of ours.
- `mods/<mod-id>` – one Gradle subproject per mod, each producing its own JAR.
- `testmod` – technical test mod, never published.
- Allowed dependency direction: `mods/* → core`. Mod-to-mod only via **optional** integration
  (declared as `suggests`/`recommends` in `fabric.mod.json`, loaded behind
  `FabricLoader.isModLoaded` checks) – never hard, never circular.
- `core` is its own Fabric mod (`true_core`) and is bundled into every mod via jar-in-jar (ADR-0006).

### Client/server separation
- Loom `splitEnvironmentSourceSets()`: `src/main` (common + server) and `src/client`.
- Client-only code (rendering, screens, keybinds, client networking receivers) lives only in `client`.
- Entry points: `ModInitializer` (common), `ClientModInitializer` (client),
  optionally `DedicatedServerModInitializer`.
- All gameplay state is decided by the server; clients send intent, never results.

### Networking
- Fabric Networking API with typed custom payloads (`CustomPacketPayload` + `StreamCodec`, Mojang names).
- Every server-bound packet is validated (permissions, ranges, rate) on the server thread.

### Configuration
- Common/server config: server-authoritative, synced to client when needed.
- Client config: local only.
- JSON files in `config/<modid>.json`, defined by a `ConfigSpec` (Mojang Codec) in `true_core` (ADR-0007).

## 3. Launcher (Phase 4) – outline
- Tauri (Rust core) + React/TypeScript UI.
- Microsoft authentication via the official Microsoft identity platform → Xbox Live → XSTS →
  Minecraft services; ownership check via Minecraft services API. Tokens stored in the OS
  credential store, never in plain files.
- Instances are isolated directories (game dir, mods, configs, saves).
- Uses official Mojang version manifests and Fabric Meta API for installation.

## 4. Backend (Phase 3) – outline
- NestJS API, PostgreSQL (catalog, versions, dependencies, packs), S3-compatible object
  storage for JARs and media, CDN in front of downloads.
- Every artifact has a SHA-256 / SHA-512 hash; the launcher verifies hashes before use.
- Mod releases signed (method to be decided in Phase 3).

## 5. Community packs (Phase 5) – outline
- Pack = versioned manifest (JSON) + bounded config overrides + references
  `(modId, version)` to official releases. Schema validated server-side.

## 6. Proposed repository structure

Recommendation (ADR-0004, proposed): **one monorepo now**, new top-level folders created only
when their phase starts.

```
MavenMC/
├── README.md
├── CLAUDE.md
├── .gitignore
├── docs/
│   ├── decisions/          # ADRs
│   └── phases/             # PHASE_XX.md plans + completion reports
├── minecraft/              # Phase 1: Gradle multi-project (Fabric)
│   ├── settings.gradle(.kts)
│   ├── build.gradle(.kts)
│   ├── gradle.properties   # single source of truth for versions
│   ├── gradle/             # wrapper + version catalog (libs.versions.toml)
│   ├── build-logic/        # convention plugins (shared Loom/Java setup)
│   ├── core/
│   ├── testmod/
│   └── mods/               # Phase 2+
├── launcher/               # Phase 4
├── backend/                # Phase 3
├── web/                    # Phase 5
├── servers/                # Phase 6
└── .github/workflows/      # CI
```

Keeping the Gradle build in `minecraft/` isolates the Java toolchain from the Node/Rust
toolchains that come later.
