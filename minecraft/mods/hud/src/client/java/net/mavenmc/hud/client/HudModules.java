package net.mavenmc.hud.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import net.mavenmc.hud.api.HudModule;
import net.mavenmc.hud.config.HudConfig;
import net.mavenmc.hud.layout.ModuleLayout;

/** All registered HUD modules in drawing order. */
public final class HudModules {
    private static final List<HudModule> MODULES = new CopyOnWriteArrayList<>();

    private HudModules() {
    }

    /** Adds a module; ids must be unique. */
    public static void register(HudModule module) {
        if (find(module.id()).isPresent()) {
            throw new IllegalStateException("A HUD module with id " + module.id() + " is already registered");
        }
        MODULES.add(module);
        TrueHudClient.LOGGER.info("[{}] HUD module registered: {}", HudConfig.MOD_ID, module.id());
    }

    public static Optional<HudModule> find(String id) {
        for (HudModule module : MODULES) {
            if (module.id().equals(id)) {
                return Optional.of(module);
            }
        }
        return Optional.empty();
    }

    /** Snapshot of all modules (for settings and editor). */
    public static List<HudModule> all() {
        return new ArrayList<>(MODULES);
    }

    /** Live list for the render loop (no copy per frame). */
    static List<HudModule> live() {
        return MODULES;
    }

    /** Current layout of a module from the config, or its default. */
    public static ModuleLayout layout(HudConfig config, HudModule module) {
        return config.layout(module.id(), module.defaultLayout());
    }
}
