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

include("core")
include("testmod")
include("releasecheck")
include(":mods:modmenu")
include(":mods:modmenuapi")
include(":mods:timber")
include(":mods:hud")
include(":mods:combat")
include(":mods:weapons")
include(":mods:backpacks")
include(":mods:accessories")
include(":mods:healthbar")
include(":mods:perspective")
include(":mods:essentials")
include(":mods:portals")
include(":mods:enchanting")
include(":mods:monsters")
