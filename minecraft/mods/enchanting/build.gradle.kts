// true_enchanting – True Enchanting: enchantment descriptions, enchanting table and grindstone improvements,
// new vanilla-style enchantments, visible enchantment effects.
// Spec: docs/specs/TRUE_ENCHANTING.md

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
    // Client game tests (src/gametest): a real client enters a world with True Enchanting.
    // Run: ./gradlew :mods:enchanting:runClientGameTest (CI wraps it in xvfb-run for a virtual display).
    // Server game tests are switched on with the first server-side package (E2).
    // The owner accepted the Minecraft EULA for automated test runs on 2026-12-02.
    configureTests {
        createSourceSet = true
        modId = "true_enchanting_gametest"
        enableGameTests = false
        enableClientGameTests = true
        eula = true
    }
}

dependencies {
    implementation(project(":core"))
    // Bundle true_core into the jar (jar-in-jar, ADR-0006).
    include(project(":core"))
}

// Known GitHub Actions issue (Fabric docs): the test framework's network synchronizer can fail on CI runners.
tasks.matching { it.name == "runClientGameTest" }.configureEach {
    (this as JavaExec).jvmArgs("-Dfabric.client.gametest.disableNetworkSynchronizer=true")
}
