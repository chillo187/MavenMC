package net.mavenmc.hud.api;

/**
 * Handed to {@link TrueHudPlugin#registerModules}. Module ids must start with the providing mod's id
 * ({@code "<mod id>:<name>"}) and be unique; a module with a wrong or duplicate id is rejected with a log
 * message (it never crashes the game).
 *
 * @since True HUD 0.1.0
 */
public interface HudModuleRegistrar {
    void register(HudModule module);

    /**
     * Adds stacks that the Ammo HUD counts in addition to the inventory and the off hand (e.g. a worn backpack).
     * Requires True HUD 0.2.0 or newer – declare {@code "breaks": {"true_hud": "<0.2.0"}} or call it only after
     * checking the True HUD version, otherwise the whole plugin is skipped on older versions.
     *
     * @since True HUD 0.2.0
     */
    void registerAmmoSource(AmmoSource source);

    /**
     * Adds own lines to the Inspector for blocks or entities of the calling mod. Requires True HUD 0.2.0 or newer
     * (see {@link #registerAmmoSource}).
     *
     * @since True HUD 0.2.0
     */
    void registerInspectorProvider(InspectorProvider provider);
}
