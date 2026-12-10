// true_modmenu – True ModMenu: lists installed mods and opens their settings (client-only).
// Spec: docs/specs/TRUE_MODMENU.md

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
    // Client game tests (src/gametest): start a real Minecraft client and click through the mods screen.
    // Run: ./gradlew :mods:modmenu:runClientGameTest (CI wraps it in xvfb-run for a virtual display).
    // The owner accepted the Minecraft EULA for automated test runs on 2026-12-02.
    configureTests {
        createSourceSet = true
        modId = "true_modmenu_gametest"
        enableGameTests = false
        enableClientGameTests = true
        eula = true
    }
}

dependencies {
    implementation(project(":core"))
    // Bundle true_core into the jar (jar-in-jar, ADR-0006).
    include(project(":core"))

    // Development only: True Timber, True HUD and True Combat are loaded in runClient and the client game test, so all True settings can
    // be tried in one place. Not a code dependency (mods stay independent) and not part of the released jar.
    localRuntime(project(":mods:timber"))
    localRuntime(project(":mods:hud"))
    localRuntime(project(":mods:combat"))
    localRuntime(project(":mods:backpacks"))
    localRuntime(project(":mods:weapons"))
    localRuntime(project(":mods:accessories"))
    localRuntime(project(":mods:healthbar"))
    localRuntime(project(":mods:perspective"))
    localRuntime(project(":mods:essentials"))
}

// Known GitHub Actions issue (Fabric docs): the test framework's network synchronizer can fail on CI runners.
tasks.matching { it.name == "runClientGameTest" }.configureEach {
    (this as JavaExec).jvmArgs("-Dfabric.client.gametest.disableNetworkSynchronizer=true")
}
