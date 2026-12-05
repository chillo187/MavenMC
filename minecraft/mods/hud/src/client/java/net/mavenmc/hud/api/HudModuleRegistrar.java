package net.mavenmc.hud.api;

/**
 * Handed to {@link TrueHudPlugin#registerModules}. Module ids must start with the providing mod's id
 * ({@code "<mod id>:<name>"}) and be unique; a module with a wrong or duplicate id is rejected with a log
 * message (it never crashes the game).
 *
 * @since True HUD 0.1.0
 */
@FunctionalInterface
public interface HudModuleRegistrar {
    void register(HudModule module);
}
