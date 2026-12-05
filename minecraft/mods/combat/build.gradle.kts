// true_combat – True Combat: new combat mechanics in one mod, each switchable (first: dodge roll).
// Spec: docs/specs/TRUE_COMBAT.md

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
    // Client game tests (same source set): ./gradlew :mods:combat:runClientGameTest (CI uses xvfb-run).
    // The owner accepted the Minecraft EULA for automated test runs on 2026-12-02.
    configureTests {
        createSourceSet = true
        modId = "true_combat_gametest"
        enableGameTests = true
        enableClientGameTests = true
        eula = true
    }
}

dependencies {
    implementation(project(":core"))
    // Bundle true_core into the jar (jar-in-jar, ADR-0006).
    include(project(":core"))

    // Player Animation Library (MIT, ADR-0014), bundled so players install one jar.
    val palVersion = providers.gradleProperty("pal_version").get()
    implementation("maven.modrinth:player-animation-library:$palVersion")
    include("maven.modrinth:player-animation-library:$palVersion")

    // Bendable Cuboids (MIT, ADR-0016): bends arms and legs from PAL's bend keyframes. Recommended, not bundled
    // (the author asks not to); on the runtime classpath so development runs look like a player's game.
    runtimeOnly("maven.modrinth:bendable-cuboids:${providers.gradleProperty("bendable_cuboids_version").get()}")

    // Optional True HUD integration (spec D11): compile the client code against True HUD's jar, never bundle it.
    "clientCompileOnly"(files(rootProject.project(":mods:hud").tasks.named("jar")))
}

// Known GitHub Actions issue (Fabric docs): the test framework's network synchronizer can fail on CI runners.
tasks.matching { it.name == "runClientGameTest" }.configureEach {
    (this as JavaExec).jvmArgs("-Dfabric.client.gametest.disableNetworkSynchronizer=true")
    // Animation test bench (AnimationBench): -Pbench=<animation ids> prints contact sheets into the log.
    providers.gradleProperty("bench").orNull?.let { jvmArgs("-Dtruecombat.bench=$it") }
}
