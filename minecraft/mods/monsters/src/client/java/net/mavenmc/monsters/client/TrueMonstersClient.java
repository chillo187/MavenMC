package net.mavenmc.monsters.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.mavenmc.monsters.ashguardian.AshGuardians;
import net.mavenmc.monsters.blossommoth.BlossomMoths;
import net.mavenmc.monsters.carnivorousplant.CarnivorousPlants;
import net.mavenmc.monsters.client.ashguardian.AshGuardianModel;
import net.mavenmc.monsters.client.ashguardian.AshGuardianRenderer;
import net.mavenmc.monsters.client.blossommoth.BlossomMothModel;
import net.mavenmc.monsters.client.blossommoth.BlossomMothRenderer;
import net.mavenmc.monsters.client.carnivorousplant.CarnivorousPlantModel;
import net.mavenmc.monsters.client.carnivorousplant.CarnivorousPlantRenderer;
import net.mavenmc.monsters.client.dryad.DryadModel;
import net.mavenmc.monsters.client.dryad.DryadRenderer;
import net.mavenmc.monsters.client.flameghost.FlameGhostModel;
import net.mavenmc.monsters.client.flameghost.FlameGhostRenderer;
import net.mavenmc.monsters.client.forestspider.ForestSpiderModel;
import net.mavenmc.monsters.client.forestspider.ForestSpiderRenderer;
import net.mavenmc.monsters.client.foreststag.ForestStagModel;
import net.mavenmc.monsters.client.foreststag.ForestStagRenderer;
import net.mavenmc.monsters.client.frilllizard.FrillLizardModel;
import net.mavenmc.monsters.client.frilllizard.FrillLizardRenderer;
import net.mavenmc.monsters.client.ghoststump.GhostStumpModel;
import net.mavenmc.monsters.client.ghoststump.GhostStumpRenderer;
import net.mavenmc.monsters.client.lanternslime.LanternSlimeModel;
import net.mavenmc.monsters.client.lanternslime.LanternSlimeRenderer;
import net.mavenmc.monsters.client.magmabeetle.MagmaBeetleModel;
import net.mavenmc.monsters.client.magmabeetle.MagmaBeetleRenderer;
import net.mavenmc.monsters.client.magmamonitor.MagmaMonitorModel;
import net.mavenmc.monsters.client.magmamonitor.MagmaMonitorRenderer;
import net.mavenmc.monsters.client.mudblaze.MudBlazeRenderer;
import net.mavenmc.monsters.client.rootbiter.RootBiterModel;
import net.mavenmc.monsters.client.rootbiter.RootBiterRenderer;
import net.mavenmc.monsters.dryad.Dryads;
import net.mavenmc.monsters.flameghost.FlameGhosts;
import net.mavenmc.monsters.forestspider.ForestSpiders;
import net.mavenmc.monsters.foreststag.ForestStags;
import net.mavenmc.monsters.frilllizard.FrillLizards;
import net.mavenmc.monsters.ghoststump.GhostStumps;
import net.mavenmc.monsters.lanternslime.LanternSlimes;
import net.mavenmc.monsters.magmabeetle.MagmaBeetles;
import net.mavenmc.monsters.magmamonitor.MagmaMonitors;
import net.mavenmc.monsters.mudblaze.MudBlazes;
import net.mavenmc.monsters.rootbiter.RootBiters;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

/** Client side of True Monsters: models and renderers (the mud ball and the spider thread fly as their items, like the snowball). */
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
        ModelLayerRegistry.registerModelLayer(ForestSpiderModel.LAYER, ForestSpiderModel::createBodyLayer);
        EntityRendererRegistry.register(ForestSpiders.FOREST_SPIDER, ForestSpiderRenderer::new);
        EntityRendererRegistry.register(ForestSpiders.SPIDER_THREAD, ThrownItemRenderer::new);
        ModelLayerRegistry.registerModelLayer(GhostStumpModel.LAYER, GhostStumpModel::createBodyLayer);
        EntityRendererRegistry.register(GhostStumps.GHOST_STUMP, GhostStumpRenderer::new);
        ModelLayerRegistry.registerModelLayer(DryadModel.LAYER, DryadModel::createBodyLayer);
        EntityRendererRegistry.register(Dryads.DRYAD, DryadRenderer::new);
        ModelLayerRegistry.registerModelLayer(CarnivorousPlantModel.LAYER, CarnivorousPlantModel::createBodyLayer);
        EntityRendererRegistry.register(CarnivorousPlants.CARNIVOROUS_PLANT, CarnivorousPlantRenderer::new);
        ModelLayerRegistry.registerModelLayer(FrillLizardModel.LAYER, FrillLizardModel::createBodyLayer);
        EntityRendererRegistry.register(FrillLizards.FRILL_LIZARD, FrillLizardRenderer::new);
        EntityRendererRegistry.register(FrillLizards.LIZARD_SPIT, ThrownItemRenderer::new);
    }
}
