package net.mavenmc.weapons.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.mavenmc.weapons.client.dummy.DummyDamageNumbers;
import net.mavenmc.weapons.client.dummy.TrainingDummyModel;
import net.mavenmc.weapons.client.dummy.TrainingDummyRenderer;
import net.mavenmc.weapons.client.hitmarker.HitMarkerClient;
import net.mavenmc.weapons.dummy.TrainingDummies;

/** Client part of True Weapons: hit markers for ranged weapons, training dummy rendering and damage numbers. */
public final class TrueWeaponsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HitMarkerClient.register();
        ModelLayerRegistry.registerModelLayer(TrainingDummyModel.LAYER, TrainingDummyModel::createLayer);
        EntityRendererRegistry.register(TrainingDummies.TYPE, TrainingDummyRenderer::new);
        DummyDamageNumbers.register();
    }
}
