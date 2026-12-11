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
