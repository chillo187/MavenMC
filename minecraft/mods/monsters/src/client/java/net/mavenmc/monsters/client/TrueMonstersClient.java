package net.mavenmc.monsters.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.mavenmc.monsters.ashguardian.AshGuardians;
import net.mavenmc.monsters.client.ashguardian.AshGuardianModel;
import net.mavenmc.monsters.client.ashguardian.AshGuardianRenderer;
import net.mavenmc.monsters.client.flameghost.FlameGhostModel;
import net.mavenmc.monsters.client.flameghost.FlameGhostRenderer;
import net.mavenmc.monsters.client.magmabeetle.MagmaBeetleModel;
import net.mavenmc.monsters.client.magmabeetle.MagmaBeetleRenderer;
import net.mavenmc.monsters.client.magmamonitor.MagmaMonitorModel;
import net.mavenmc.monsters.client.magmamonitor.MagmaMonitorRenderer;
import net.mavenmc.monsters.flameghost.FlameGhosts;
import net.mavenmc.monsters.magmabeetle.MagmaBeetles;
import net.mavenmc.monsters.magmamonitor.MagmaMonitors;

/** Client side of True Monsters: models and renderers. */
public final class TrueMonstersClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelLayerRegistry.registerModelLayer(MagmaMonitorModel.LAYER, MagmaMonitorModel::createBodyLayer);
        EntityRendererRegistry.register(MagmaMonitors.MAGMA_MONITOR, MagmaMonitorRenderer::new);
        ModelLayerRegistry.registerModelLayer(AshGuardianModel.LAYER, AshGuardianModel::createBodyLayer);
        EntityRendererRegistry.register(AshGuardians.ASH_GUARDIAN, AshGuardianRenderer::new);
        ModelLayerRegistry.registerModelLayer(FlameGhostModel.LAYER, FlameGhostModel::createBodyLayer);
        EntityRendererRegistry.register(FlameGhosts.FLAME_GHOST, FlameGhostRenderer::new);
        ModelLayerRegistry.registerModelLayer(MagmaBeetleModel.LAYER, MagmaBeetleModel::createBodyLayer);
        EntityRendererRegistry.register(MagmaBeetles.MAGMA_BEETLE, MagmaBeetleRenderer::new);
    }
}
