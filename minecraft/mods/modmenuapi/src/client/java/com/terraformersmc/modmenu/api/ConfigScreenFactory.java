/*
 * Mod Menu API – copied from TerraformersMC Mod Menu 21.0.3 (MIT License, Copyright (c) 2018-2020 Prospector,
 * full text in LICENSE_modmenu). Same package, names and signatures, so mods built against Mod Menu work with
 * True ModMenu alone. Only the bodies of the static helpers differ: they lead to True ModMenu. ADR-0020.
 */
package com.terraformersmc.modmenu.api;

import net.minecraft.client.gui.screens.Screen;

@FunctionalInterface
public interface ConfigScreenFactory<S extends Screen> {
    S create(Screen parent);
}
