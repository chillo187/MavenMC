package net.mavenmc.weapons.client;

import net.fabricmc.api.ClientModInitializer;
import net.mavenmc.weapons.client.hitmarker.HitMarkerClient;

/** Client part of True Weapons: hit markers for ranged weapons. */
public final class TrueWeaponsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HitMarkerClient.register();
    }
}
