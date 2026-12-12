// MavenMC – Gradle multi-project build for all Fabric mods.
// Versions live in gradle.properties (single source of truth, ADR-0003).

pluginManagement {
    val loomVersion = providers.gradleProperty("loom_version").get()

    // Shared convention plugin "mavenmc.fabric-mod" (see build-logic/).
    includeBuild("build-logic")

    repositories {
        maven("https://maven.fabricmc.net/") { name = "Fabric" }
        mavenCentral()
        gradlePluginPortal()
    }

    plugins {
        id("net.fabricmc.fabric-loom") version loomVersion
    }
}

rootProject.name = "mavenmc"

// Port branch port/26.4-modmenu: only True ModMenu and what it bundles (main keeps all mods on 26.3).
include("core")
include("releasecheck")
include(":mods:modmenu")
include(":mods:modmenuapi")
