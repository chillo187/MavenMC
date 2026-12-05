// true_testmod – technical test mod. Never published.

plugins {
    id("mavenmc.fabric-mod")
}

loom {
    mods {
        // Load true_core as its own mod in the development environment.
        register("true_core") {
            sourceSet("main", ":core")
        }
    }
}

fabricApi {
    // Generated resources (models, lang, loot tables) are written to src/main/generated and committed.
    configureDataGeneration {
        client = true
    }

    // Server game tests (src/gametest) run automatically with `build`: a headless dedicated server starts
    // with true_core + true_testmod and runs every @GameTest. The owner accepted the Minecraft EULA for
    // this automated test server on 2026-12-02.
    configureTests {
        createSourceSet = true
        modId = "true_testmod_gametest"
        enableGameTests = true
        enableClientGameTests = false
        eula = true
    }
}

dependencies {
    implementation(project(":core"))
    // Bundle true_core into the testmod jar (jar-in-jar, ADR-0006).
    include(project(":core"))
}
