package net.mavenmc.hud.api;

/**
 * Entry point for other mods that add their own HUD modules to True HUD (spec E7).
 *
 * <p>Declare the class in the other mod's {@code fabric.mod.json} under the entrypoint key {@code "true_hud"} and
 * list True HUD under {@code "suggests"} (optional dependency, the mod must run without it):
 *
 * <pre>{@code
 * "entrypoints": { "true_hud": ["net.mavenmc.dodge.client.DodgeHudPlugin"] },
 * "suggests": { "true_hud": "*" }
 * }</pre>
 *
 * True HUD calls {@link #registerModules} once while the client starts. The modules appear in the HUD editor
 * (place, size, eye to show/hide) like the built-in ones; their layout is stored in True HUD's config under the
 * module id. Guide: {@code docs/guides/TRUE_HUD_MODULES.md}.
 *
 * @since True HUD 0.1.0
 */
@FunctionalInterface
public interface TrueHudPlugin {
    /** Entry point key in {@code fabric.mod.json}. */
    String ENTRYPOINT = "true_hud";

    void registerModules(HudModuleRegistrar registrar);
}
