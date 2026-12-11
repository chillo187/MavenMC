/*
 * Mod Menu API – copied from TerraformersMC Mod Menu 21.0.3 (MIT License, Copyright (c) 2018-2020 Prospector,
 * full text in LICENSE_modmenu). Same package, names and signatures, so mods built against Mod Menu work with
 * True ModMenu alone. Only the bodies of the static helpers differ: they lead to True ModMenu. ADR-0020.
 */
package com.terraformersmc.modmenu.api;

import net.minecraft.network.chat.Component;

public interface UpdateInfo {
    boolean isUpdateAvailable();

    default Component getUpdateMessage() {
        return null;
    }

    String getDownloadLink();

    UpdateChannel getUpdateChannel();
}
