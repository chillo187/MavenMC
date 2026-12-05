// true_weapons – True Weapons: melee weapons in eight materials and ranged weapons in four tiers for True Combat.
// Spec: docs/specs/TRUE_WEAPONS.md. Connects to True Combat by data only (no code dependency).

plugins {
    id("mavenmc.fabric-mod")
}

loom {
    mods {
        // True Combat (localRuntime below) needs true_core: load it as its own mod in the development environment.
        register("true_core") {
            sourceSet("main", ":core")
        }
    }
}

fabricApi {
    // Server game tests (src/gametest) run with every `build` on a headless dedicated server.
    // The owner accepted the Minecraft EULA for automated test runs on 2026-12-02.
    configureTests {
        createSourceSet = true
        modId = "true_weapons_gametest"
        enableGameTests = true
        enableClientGameTests = false
        eula = true
    }
}

dependencies {
    // True Combat in development runs and game tests only (weapon types, combos); never a compile dependency.
    localRuntime(project(":mods:combat"))
}
