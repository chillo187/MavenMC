// true_core – minimal shared library for all MavenMC mods (ADR-0006).
// Only add code here that at least two mods need today.

plugins {
    id("mavenmc.fabric-mod")
}

dependencies {
    // Mod Menu (TerraformersMC) API, compile time only: True Core's "modmenu" entrypoint lets Mod Menu open the
    // True settings screen. Not bundled; players without Mod Menu are not affected.
    "clientCompileOnly"("maven.modrinth:modmenu:${providers.gradleProperty("modmenu_version").get()}")
}

// Client classes of True Core (settings screen, Mod Menu entrypoint) for mods that compile against them:
// `"clientImplementation"(project(path = ":core", configuration = "clientClasses"))`.
// (A plain project dependency only exposes the main source set.)
val clientClasses by configurations.creating {
    isCanBeConsumed = true
    isCanBeResolved = false
}
artifacts {
    add(clientClasses.name, sourceSets.getByName("client").java.destinationDirectory) {
        builtBy(tasks.named("compileClientJava"))
    }
}
