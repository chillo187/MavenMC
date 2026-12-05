import java.util.Properties

plugins {
    `kotlin-dsl`
}

// Read the Loom version from the main build's gradle.properties, so versions stay in one place.
val mainBuildProperties = Properties().apply {
    rootDir.resolve("../gradle.properties").inputStream().use { load(it) }
}
val loomVersion: String = mainBuildProperties.getProperty("loom_version")

dependencies {
    implementation("net.fabricmc.fabric-loom:net.fabricmc.fabric-loom.gradle.plugin:$loomVersion")
}
