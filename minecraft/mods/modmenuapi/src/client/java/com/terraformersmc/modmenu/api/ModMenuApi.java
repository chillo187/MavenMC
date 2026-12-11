/*
 * Mod Menu API – copied from TerraformersMC Mod Menu 21.0.3 (MIT License, Copyright (c) 2018-2020 Prospector,
 * full text in LICENSE_modmenu). Same package, names and signatures, so mods built against Mod Menu work with
 * True ModMenu alone. Only the bodies of the static helpers differ: they lead to True ModMenu. ADR-0020.
 */
package com.terraformersmc.modmenu.api;

import java.lang.reflect.Constructor;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public interface ModMenuApi {
    /** Opens the mod list – here True ModMenu's list. */
    static Screen createModsScreen(Screen previous) {
        try {
            Constructor<?> screen = Class.forName("net.mavenmc.modmenu.client.screen.ModsScreen").getConstructor(Screen.class);
            return (Screen) screen.newInstance(previous);
        } catch (ReflectiveOperationException | LinkageError e) {
            throw new IllegalStateException("True ModMenu is not available", e);
        }
    }

    static Component createModsButtonText() {
        return Component.translatable("true_modmenu.button.mods");
    }

    default ConfigScreenFactory<?> getModConfigScreenFactory() {
        return screen -> null;
    }

    default UpdateChecker getUpdateChecker() {
        return null;
    }

    default Map<String, ConfigScreenFactory<?>> getProvidedConfigScreenFactories() {
        return Map.of();
    }

    default Map<String, UpdateChecker> getProvidedUpdateCheckers() {
        return Map.of();
    }

    default void attachModpackBadges(Consumer<String> consumer) {
    }
}
