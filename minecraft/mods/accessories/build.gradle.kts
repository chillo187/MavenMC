// true_accessories – True Accessories: jewellery and accessories in Trinkets slots (head piece, glasses, necklace,
// elytra, two rings, belt, gloves). Spec: docs/specs/TRUE_ACCESSORIES.md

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
    // Client game tests (same source set): ./gradlew :mods:accessories:runClientGameTest (CI uses xvfb-run).
    // The owner accepted the Minecraft EULA for automated test runs on 2026-12-02.
    configureTests {
        createSourceSet = true
        modId = "true_accessories_gametest"
        enableGameTests = true
        enableClientGameTests = true
        eula = true
    }
}

dependencies {
    implementation(project(":core"))
    // Bundle true_core into the jar (jar-in-jar, ADR-0006).
    include(project(":core"))

    // Trinkets Updated (MIT): the accessory slots. Bundled so players install one jar (ADR-0018, same library and
    // version as True Backpacks; Fabric Loader keeps one copy).
    val trinketsVersion = providers.gradleProperty("trinkets_version").get()
    implementation("maven.modrinth:trinkets-updated:$trinketsVersion")
    include("maven.modrinth:trinkets-updated:$trinketsVersion")
}

// Known GitHub Actions issue (Fabric docs): the test framework's network synchronizer can fail on CI runners.
tasks.matching { it.name == "runClientGameTest" }.configureEach {
    (this as JavaExec).jvmArgs("-Dfabric.client.gametest.disableNetworkSynchronizer=true")
    // PREVIEW ONLY (branch feature/accessories-ui-preview): start with Trinkets' grouped sidebar layout.
    doFirst {
        val dir = (this as JavaExec).workingDir.resolve("config")
        dir.mkdirs()
        dir.resolve("trinkets.json").writeText("{\"uiStyle\": \"grouped_sidebar\"}")
    }
}
