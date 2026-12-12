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
            sourceSet("client", ":core")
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

/** Shader pack for the development run, see installShaderPack. */
val shaderPack by configurations.creating

dependencies {
    implementation(project(":core"))
    // True Core's client classes (True settings screen, ADR-0019).
    "clientImplementation"(project(path = ":core", configuration = "clientClasses"))
    "gametestImplementation"(project(path = ":core", configuration = "clientClasses"))
    // Bundle true_core into the jar (jar-in-jar, ADR-0006).
    include(project(":core"))
    // Bundle the Mod Menu API (MIT) so other mods' settings open without Mod Menu; it steps back when Mod Menu is
    // installed (ADR-0020).
    include(project(":mods:modmenuapi"))
    // The client game test registers settings through the Mod Menu API like other mods (same API as the bundled copy).
    "gametestCompileOnly"("maven.modrinth:modmenu:${providers.gradleProperty("modmenu_version").get()}")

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
    localRuntime(project(":mods:portals"))
    localRuntime(project(":mods:enchanting"))
    localRuntime(project(":mods:monsters"))

    // Development only (owner decision 2026-12-10): every combined run also has Sodium and Iris, like many players.
    localRuntime("maven.modrinth:sodium:${providers.gradleProperty("sodium_version").get()}")
    localRuntime("maven.modrinth:iris:${providers.gradleProperty("iris_version").get()}")
    shaderPack("maven.modrinth:complementary-reimagined:${providers.gradleProperty("shader_pack_version").get()}@zip")

    // Optional (-PwithModMenu): the combined run with the original Mod Menu mod installed too, to check that True
    // ModMenu takes its place (ADR-0020). Without it, the bundled Mod Menu API is loaded like in the released jar.
    if (providers.gradleProperty("withModMenu").isPresent) {
        localRuntime("maven.modrinth:modmenu:${providers.gradleProperty("modmenu_version").get()}")
        localRuntime("maven.modrinth:placeholder-api:${providers.gradleProperty("placeholder_api_version").get()}")
    } else {
        localRuntime(project(":mods:modmenuapi"))
    }
}

// The shader pack for the test runs: downloaded from Modrinth, never committed or redistributed. It is switched on the
// first time; afterwards the choice made in the game stays (Iris: K toggles shaders, O opens the list).
val installShaderPack by tasks.registering(Copy::class) {
    from(shaderPack)
    into(layout.projectDirectory.dir("run/shaderpacks"))
    rename { "ComplementaryReimagined.zip" }
    val irisSettings = layout.projectDirectory.file("run/config/iris.properties").asFile
    doLast {
        if (!irisSettings.exists()) {
            irisSettings.parentFile.mkdirs()
            irisSettings.writeText("enableShaders=true\nshaderPack=ComplementaryReimagined.zip\n")
        }
    }
}
tasks.matching { it.name == "runClient" }.configureEach { dependsOn(installShaderPack) }

// Known GitHub Actions issue (Fabric docs): the test framework's network synchronizer can fail on CI runners.
tasks.matching { it.name == "runClientGameTest" }.configureEach {
    (this as JavaExec).jvmArgs("-Dfabric.client.gametest.disableNetworkSynchronizer=true")
}
