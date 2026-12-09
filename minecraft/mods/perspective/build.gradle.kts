// true_perspective – True Perspective: five views on F5 (client-only).
// Spec: docs/specs/TRUE_PERSPECTIVE.md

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
    // Client game tests (src/gametest): a real client enters a world, presses F5 and aims.
    // Run: ./gradlew :mods:perspective:runClientGameTest (CI wraps it in xvfb-run for a virtual display).
    // The owner accepted the Minecraft EULA for automated test runs on 2026-12-02.
    configureTests {
        createSourceSet = true
        modId = "true_perspective_gametest"
        enableGameTests = false
        enableClientGameTests = true
        eula = true
    }
}

dependencies {
    implementation(project(":core"))
    // Bundle true_core into the jar (jar-in-jar, ADR-0006).
    include(project(":core"))

    // Development only (runClient and client game test): mods that read the player's aim or draw on him. Not a code dependency.
    localRuntime(project(":mods:combat"))
    localRuntime(project(":mods:healthbar"))
    localRuntime(project(":mods:backpacks"))
}

// Known GitHub Actions issue (Fabric docs): the test framework's network synchronizer can fail on CI runners.
tasks.matching { it.name == "runClientGameTest" }.configureEach {
    (this as JavaExec).jvmArgs("-Dfabric.client.gametest.disableNetworkSynchronizer=true")
}
