// Release check – starts the finished jars in a normal Minecraft (no development environment). Never published.
// Guide: docs/guides/RELEASING_A_MOD.md. Runs in CI (.github/workflows/release-check.yml):
//   ./gradlew :releasecheck:checkPlain :releasecheck:checkSodium :releasecheck:checkShaders :releasecheck:checkModMenu -PreleaseJars=<folder>

import net.fabricmc.loom.task.prod.ClientProductionRunTask

plugins {
    id("mavenmc.fabric-mod")
}

fabricApi {
    configureTests {
        createSourceSet = true
        modId = "true_releasecheck_gametest"
        enableGameTests = false
        enableClientGameTests = true
        eula = true
    }
}

val fabricApiVersion = providers.gradleProperty("fabric_api_version").get()
val runtimeMods by configurations.creating { isTransitive = false }
val shaderMods by configurations.creating { isTransitive = false }
val modMenuMods by configurations.creating { isTransitive = false }
val shaderPack by configurations.creating
val bendableMods by configurations.creating { isTransitive = false }

dependencies {
    runtimeMods("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")
    // Not part of the Fabric API jar that players use.
    runtimeMods(fabricApi.module("fabric-client-gametest-api-v1", fabricApiVersion))
    shaderMods("maven.modrinth:sodium:${providers.gradleProperty("sodium_version").get()}")
    shaderMods("maven.modrinth:iris:${providers.gradleProperty("iris_version").get()}")
    // The original Mod Menu next to True ModMenu (ADR-0020): True ModMenu must take its place.
    modMenuMods("maven.modrinth:modmenu:${providers.gradleProperty("modmenu_version").get()}")
    modMenuMods("maven.modrinth:placeholder-api:${providers.gradleProperty("placeholder_api_version").get()}")
    // True Combat recommends Bendable Cuboids (separate library, not bundled): checked together once.
    bendableMods("maven.modrinth:bendable-cuboids:${providers.gradleProperty("bendable_cuboids_version").get()}")
    shaderPack("maven.modrinth:complementary-reimagined:${providers.gradleProperty("shader_pack_version").get()}@zip")
}

val checkMod by tasks.registering(Jar::class) {
    archiveClassifier = "gametest"
    from(sourceSets.named("gametest").map { it.output })
}

val releaseJars = providers.gradleProperty("releaseJars").map { fileTree(it) { include("*.jar") } }

fun check(name: String, shaders: Boolean, modMenu: Boolean = false, bendable: Boolean = false) = tasks.register<ClientProductionRunTask>("check$name") {
    mods.setFrom(checkMod, runtimeMods)
    if (releaseJars.isPresent) {
        mods.from(releaseJars)
    }
    if (shaders) {
        mods.from(shaderMods)
    }
    if (modMenu) {
        mods.from(modMenuMods)
    }
    if (bendable) {
        mods.from(bendableMods)
    }
    jvmArgs.add("-Dfabric.client.gametest")
    // Known GitHub Actions issue (Fabric docs): the network synchronizer can fail on CI runners.
    jvmArgs.add("-Dfabric.client.gametest.disableNetworkSynchronizer=true")
    runDir = layout.buildDirectory.dir("check$name")
}

check("Plain", false)
check("Sodium", true)
check("ModMenu", false, modMenu = true)
check("Bendable", false, bendable = true)

val preparePack by tasks.registering(Copy::class) {
    from(shaderPack)
    into(layout.buildDirectory.dir("checkShaders/shaderpacks"))
    rename { "pack.zip" }
    val irisSettings = layout.buildDirectory.file("checkShaders/config/iris.properties").get().asFile
    doLast {
        irisSettings.parentFile.mkdirs()
        irisSettings.writeText("enableShaders=true\nshaderPack=pack.zip\n")
    }
}
check("Shaders", true).configure { dependsOn(preparePack) }
