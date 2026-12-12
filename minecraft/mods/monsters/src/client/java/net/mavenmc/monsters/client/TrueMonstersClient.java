package net.mavenmc.monsters.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.mavenmc.monsters.client.magmamonitor.MagmaMonitorModel;
import net.mavenmc.monsters.client.magmamonitor.MagmaMonitorRenderer;
import net.mavenmc.monsters.magmamonitor.MagmaMonitors;

/** Client side of True Monsters: models and renderers. */
public final class TrueMonstersClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelLayerRegistry.registerModelLayer(MagmaMonitorModel.LAYER, MagmaMonitorModel::createBodyLayer);
        EntityRendererRegistry.register(MagmaMonitors.MAGMA_MONITOR, MagmaMonitorRenderer::new);
    }
}
