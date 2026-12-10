// true_essentials – True Essentials: quality-of-life features (sorting and transferring items, ...).
// Spec: docs/specs/TRUE_ESSENTIALS.md

plugins {
    id("mavenmc.fabric-mod")
}

loom {
    // Trinkets (compile only, for the optional True Backpacks integration) would add its interfaces to Minecraft classes
    // in the whole compile classpath; True Essentials uses none of them.
    interfaceInjection {
        enableDependencyInterfaceInjection.set(false)
    }
    mods {
        // Load true_core as its own mod in the development environment.
        register("true_core") {
            sourceSet("main", ":core")
        }
    }
}

fabricApi {
    // Server game tests (src/gametest) run with every `build` on a headless dedicated server.
    // Client game tests (same source set): ./gradlew :mods:essentials:runClientGameTest (CI uses xvfb-run).
    // The owner accepted the Minecraft EULA for automated test runs on 2026-12-02.
    configureTests {
        createSourceSet = true
        modId = "true_essentials_gametest"
        enableGameTests = true
        enableClientGameTests = true
        eula = true
    }
}

dependencies {
    implementation(project(":core"))
    // Bundle true_core into the jar (jar-in-jar, ADR-0006).
    include(project(":core"))

    // Development only (runClient and game tests): mods that share inventory screens or the R key. Not a code dependency.
    localRuntime(project(":mods:backpacks"))
    localRuntime(project(":mods:accessories"))
    localRuntime(project(":mods:combat"))

    // Optional True Backpacks integration (star on new items in the worn backpack): compile against its jar and the
    // Trinkets API it uses, never bundle them. The code runs only when True Backpacks is installed.
    val backpacksJar = files(rootProject.project(":mods:backpacks").tasks.named("jar"))
    val trinkets = "maven.modrinth:trinkets-updated:${providers.gradleProperty("trinkets_version").get()}"
    "clientCompileOnly"(backpacksJar)
    "clientCompileOnly"(trinkets)
    "gametestCompileOnly"(backpacksJar)
    "gametestCompileOnly"(trinkets)
}

// Known GitHub Actions issue (Fabric docs): the test framework's network synchronizer can fail on CI runners.
tasks.matching { it.name == "runClientGameTest" }.configureEach {
    (this as JavaExec).jvmArgs("-Dfabric.client.gametest.disableNetworkSynchronizer=true")
}
