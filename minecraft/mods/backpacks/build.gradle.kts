// true_backpacks – True Backpacks: tiered backpacks you carry, place like a chest and wear on your back.
// Spec: docs/specs/TRUE_BACKPACKS.md

plugins {
    id("mavenmc.fabric-mod")
}

// The True HUD module API lives in True HUD's client source set, which a plain project dependency does not expose.
evaluationDependsOn(":mods:hud")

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
    // Client game tests (same source set): ./gradlew :mods:backpacks:runClientGameTest (CI uses xvfb-run).
    // The owner accepted the Minecraft EULA for automated test runs on 2026-12-02.
    configureTests {
        createSourceSet = true
        modId = "true_backpacks_gametest"
        enableGameTests = true
        enableClientGameTests = true
        eula = true
    }
}

dependencies {
    implementation(project(":core"))
    // Bundle true_core into the jar (jar-in-jar, ADR-0006).
    include(project(":core"))

    // Trinkets Updated (MIT): the back slot. Bundled so players install one jar (ADR-0018).
    val trinketsVersion = providers.gradleProperty("trinkets_version").get()
    implementation("maven.modrinth:trinkets-updated:$trinketsVersion")
    include("maven.modrinth:trinkets-updated:$trinketsVersion")

    // Optional True HUD integration (spec section 3): compile the client code against True HUD's jar, never bundle it.
    "clientCompileOnly"(files(rootProject.project(":mods:hud").tasks.named("jar")))
}

// Known GitHub Actions issue (Fabric docs): the test framework's network synchronizer can fail on CI runners.
tasks.matching { it.name == "runClientGameTest" }.configureEach {
    (this as JavaExec).jvmArgs("-Dfabric.client.gametest.disableNetworkSynchronizer=true")
}
