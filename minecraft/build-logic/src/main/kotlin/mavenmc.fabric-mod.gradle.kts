// Convention plugin shared by every MavenMC Fabric mod.
//
// - Mod id:      "true_" + project directory name (core -> true_core, testmod -> true_testmod)
// - Mod version: "mod_version" in the project's own gradle.properties, suffixed with "+mc<minecraft_version>"
// - Toolchain, Minecraft, Fabric Loader and Fabric API versions come from the root gradle.properties.

plugins {
    id("net.fabricmc.fabric-loom")
}

val javaVersion = providers.gradleProperty("java_version").get().toInt()
val minecraftVersion = providers.gradleProperty("minecraft_version").get()
val loaderVersion = providers.gradleProperty("loader_version").get()
val fabricApiVersion = providers.gradleProperty("fabric_api_version").get()

val modId = "true_${project.name}"
val modVersion = findProperty("mod_version")?.toString()
    ?: error("Missing 'mod_version' in ${project.name}/gradle.properties")

repositories {
    // Libraries published only on Modrinth Maven (e.g. Player Animation Library, ADR-0014). Every project gets it,
    // because projects that load another mod in development (localRuntime) resolve that mod's libraries too.
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
}

group = providers.gradleProperty("mod_group").get()
version = "$modVersion+mc$minecraftVersion"

base {
    archivesName = modId
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
    withSourcesJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release = javaVersion
    options.encoding = "UTF-8"
}

loom {
    // Client-only code lives in src/client, everything else in src/main.
    splitEnvironmentSourceSets()

    mods {
        register(modId) {
            sourceSet(sourceSets.main.get())
            sourceSet(sourceSets.getByName("client"))
        }
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    implementation("net.fabricmc:fabric-loader:$loaderVersion")
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")

    // Unit tests (JUnit 5 via Fabric Loader JUnit, see docs/TESTING_STRATEGY.md).
    testImplementation("net.fabricmc:fabric-loader-junit:$loaderVersion")
}

tasks.test {
    useJUnitPlatform()
}

tasks.processResources {
    val expandedVersion = project.version.toString()
    inputs.property("version", expandedVersion)
    filesMatching("fabric.mod.json") {
        expand("version" to expandedVersion)
    }
}
