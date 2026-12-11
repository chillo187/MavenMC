// true_portals – True Portals: reliable portal links, custom portals (server-side gameplay).
// Spec: docs/specs/TRUE_PORTALS.md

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
    // Server game tests (src/gametest) run with every `build` on a headless dedicated server.
    // Client game tests (same source set): ./gradlew :mods:portals:runClientGameTest (CI uses xvfb-run).
    // The owner accepted the Minecraft EULA for automated test runs on 2026-12-02.
    configureTests {
        createSourceSet = true
        modId = "true_portals_gametest"
        enableGameTests = true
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

// Lying portals register a block only when switched on; the automated tests always switch them on.
tasks.matching { it.name == "runGameTest" || it.name == "runClientGameTest" }.configureEach {
    (this as JavaExec).jvmArgs("-Dtrue_portals.lyingPortals=true")
}
