# Creating a new MavenMC mod

This guide creates a new mod `true_<name>` inside the Gradle build in `minecraft/`.
`true_testmod` is the living reference for every pattern below – copy from it.

## 1. Folder and Gradle project
Real mods live in `minecraft/mods/<name>/`; the mod id is derived from the folder name
(`mods/combat` → `true_combat`, Java package `net.mavenmc.combat`).

```
minecraft/mods/<name>/
├── build.gradle.kts
├── gradle.properties          # mod_version=0.1.0
└── src/
    ├── main/java/net/mavenmc/<name>/      # common + server code
    ├── main/resources/fabric.mod.json
    ├── main/resources/assets/true_<name>/   # textures, sounds (hand-made assets)
    ├── client/java/net/mavenmc/<name>/client/   # client-only code
    ├── test/java/...                         # unit tests (JUnit)
    └── gametest/{java,resources}/            # server game tests
```

Register it in `minecraft/settings.gradle.kts`:
```kotlin
include(":mods:<name>")
```

`build.gradle.kts` (everything else comes from the convention plugin `mavenmc.fabric-mod`):
```kotlin
plugins {
    id("mavenmc.fabric-mod")
}

loom {
    mods {
        register("true_core") { sourceSet("main", ":core") }
    }
}

fabricApi {
    configureDataGeneration { client = true }
    configureTests {
        createSourceSet = true
        modId = "true_<name>_gametest"
        enableGameTests = true
        enableClientGameTests = false
        eula = true // approved by the owner for automated test servers
    }
}

dependencies {
    implementation(project(":core"))
    include(project(":core")) // jar-in-jar, ADR-0006
}
```

## 2. fabric.mod.json
Copy `minecraft/testmod/src/main/resources/fabric.mod.json` and change `id`, `name`, `description`
and the entrypoint classes. Keep `"version": "${version}"`, `"license": "All-Rights-Reserved"` and the
`depends` block (`fabricloader`, `minecraft: ~26.3`, `java >=25`, `fabric-api`, `true_core`).
Add `"fabric-datagen"` only if the mod uses data generation.

## 3. Entrypoints and client/server separation
- `main` → `ModInitializer` in `src/main` – registrations, server logic, payload types.
- `client` → `ClientModInitializer` in `src/client` – rendering, screens, key bindings, client receivers.
- `server` → `DedicatedServerModInitializer` – only for dedicated-server-only code.
- Never reference classes from `src/client` in `src/main` (the build enforces this).
- Gameplay decisions are made on the server; the client only sends intents.

## 4. Content registration
Pattern: `testmod/.../registry/ModItems.java` and `ModBlocks.java`.
- Every item/block gets a `ResourceKey` and `properties.setId(key)` before construction.
- Block items use `new Item.Properties().useBlockDescriptionPrefix().setId(itemKey)`.
- Creative tabs via `CreativeModeTabEvents.modifyOutputEvent(...)`.
- Models, blockstates, language files and loot tables are **generated** (`runDatagen`), see
  `testmod/.../client/datagen`. Generated files live in `src/main/generated` and are committed.
  Textures are hand-made PNGs in `src/main/resources/assets/true_<name>/textures/`.

## 5. Configuration
Pattern: `testmod/.../config/TestModConfig.java`.
- A record with a `Codec` built from `ConfigField.of(codec, "name", default)` – never
  `optionalFieldOf(name, default)` (it hides default values in the file).
- Validate ranges in the codec (`Codec.intRange`, `Codec.STRING.validate(...)`).
- `ConfigSpec.of(MOD_ID, CODEC, DEFAULTS)`; load once in `onInitialize` with
  `ConfigLoader.loadFromConfigDir(spec)`. Bump `schemaVersion` and add a `ConfigMigration` when
  renaming or changing fields.

## 6. Networking
Pattern: `testmod/.../network/`.
- One `record` per message implementing `CustomPacketPayload` with `TYPE` and a `StreamCodec`.
- Register in the common initializer: `PayloadTypeRegistry.serverboundPlay()` / `clientboundPlay()`.
- Server receivers validate **every** value (ranges, permissions, distance, rate limit) before acting.
- Clients only send when `ClientPlayNetworking.canSend(TYPE)` is true.
- Add a codec round-trip unit test for every payload.

## 7. Tests (required for critical logic)
- Unit tests: `src/test/java` with JUnit 5 (`fabric-loader-junit`). Pure logic first; call
  `SharedConstants.tryDetectVersion(); Bootstrap.bootStrap();` in `@BeforeAll` when Minecraft classes are needed.
- Game tests: `src/gametest`, `@GameTest` methods taking `GameTestHelper`. They run on a headless
  dedicated server with every `build`.

## 8. Before pushing
- `./gradlew build` green locally or on a branch in CI (`.github/workflows/build.yml`).
- New dependency? Write an ADR. New decision? ADR. Update the mod's README and changelog.
- Performance-relevant change? Run the benchmark workflow and compare (`docs/PERFORMANCE_STANDARDS.md`).
