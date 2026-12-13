package net.mavenmc.monsters.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.mavenmc.monsters.ashguardian.AshGuardians;
import net.mavenmc.monsters.blossommoth.BlossomMoths;
import net.mavenmc.monsters.client.ashguardian.AshGuardianModel;
import net.mavenmc.monsters.client.ashguardian.AshGuardianRenderer;
import net.mavenmc.monsters.client.blossommoth.BlossomMothModel;
import net.mavenmc.monsters.client.blossommoth.BlossomMothRenderer;
import net.mavenmc.monsters.client.flameghost.FlameGhostModel;
import net.mavenmc.monsters.client.flameghost.FlameGhostRenderer;
import net.mavenmc.monsters.client.foreststag.ForestStagModel;
import net.mavenmc.monsters.client.foreststag.ForestStagRenderer;
import net.mavenmc.monsters.client.lanternslime.LanternSlimeModel;
import net.mavenmc.monsters.client.lanternslime.LanternSlimeRenderer;
import net.mavenmc.monsters.client.magmabeetle.MagmaBeetleModel;
import net.mavenmc.monsters.client.magmabeetle.MagmaBeetleRenderer;
import net.mavenmc.monsters.client.magmamonitor.MagmaMonitorModel;
import net.mavenmc.monsters.client.magmamonitor.MagmaMonitorRenderer;
import net.mavenmc.monsters.client.mudblaze.MudBlazeRenderer;
import net.mavenmc.monsters.client.rootbiter.RootBiterModel;
import net.mavenmc.monsters.client.rootbiter.RootBiterRenderer;
import net.mavenmc.monsters.flameghost.FlameGhosts;
import net.mavenmc.monsters.foreststag.ForestStags;
import net.mavenmc.monsters.lanternslime.LanternSlimes;
import net.mavenmc.monsters.magmabeetle.MagmaBeetles;
import net.mavenmc.monsters.magmamonitor.MagmaMonitors;
import net.mavenmc.monsters.mudblaze.MudBlazes;
import net.mavenmc.monsters.rootbiter.RootBiters;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

/** Client side of True Monsters: models and renderers (the mud ball flies as its item, like the snowball). */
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
        EntityRendererRegistry.register(MudBlazes.MUD_BLAZE, MudBlazeRenderer::new);
        EntityRendererRegistry.register(MudBlazes.MUD_BALL, ThrownItemRenderer::new);
        ModelLayerRegistry.registerModelLayer(LanternSlimeModel.LAYER, LanternSlimeModel::createBodyLayer);
        EntityRendererRegistry.register(LanternSlimes.LANTERN_SLIME, LanternSlimeRenderer::new);
        ModelLayerRegistry.registerModelLayer(ForestStagModel.LAYER, ForestStagModel::createBodyLayer);
        EntityRendererRegistry.register(ForestStags.FOREST_STAG, ForestStagRenderer::new);
        ModelLayerRegistry.registerModelLayer(RootBiterModel.LAYER, RootBiterModel::createBodyLayer);
        EntityRendererRegistry.register(RootBiters.ROOT_BITER, RootBiterRenderer::new);
        ModelLayerRegistry.registerModelLayer(BlossomMothModel.LAYER, BlossomMothModel::createBodyLayer);
        EntityRendererRegistry.register(BlossomMoths.BLOSSOM_MOTH, BlossomMothRenderer::new);
    }
}
