package net.mavenmc.monsters.client.magmamonitor;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.magmamonitor.MagmaMonitor;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.LivingEntityEmissiveLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renders the Magma Monitor: the base texture plus a glow layer for the lava cracks, eyes and throat, drawn like the
 * warden's glowing spots (vanilla emissive layer, so shader packs treat it as light). The glow pulses slowly and is
 * at full strength while the monitor breathes fire.
 */
public class MagmaMonitorRenderer extends MobRenderer<MagmaMonitor, MagmaMonitorRenderState, MagmaMonitorModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/magma_monitor/magma_monitor.png");
    private static final Identifier GLOW = TrueMonsters.id("textures/entity/magma_monitor/magma_monitor_glow.png");

    public MagmaMonitorRenderer(EntityRendererProvider.Context context) {
        super(context, new MagmaMonitorModel(context.bakeLayer(MagmaMonitorModel.LAYER)), 0.9F);
        addLayer(new LivingEntityEmissiveLayer<>(this, state -> GLOW, MagmaMonitorRenderer::glowAlpha,
                new MagmaMonitorModel(context.bakeLayer(MagmaMonitorModel.LAYER)),
                RenderTypes::entityTranslucentEmissive, false));
    }

    /** Slow "breathing" pulse between 45 % and 100 %; always 100 % while breathing fire. */
    static float glowAlpha(MagmaMonitorRenderState state, float ageInTicks) {
        if (state.breathingFire) {
            return 1.0F;
        }
        return 0.725F + 0.275F * Mth.sin(ageInTicks * 0.08F);
    }

    @Override
    public MagmaMonitorRenderState createRenderState() {
        return new MagmaMonitorRenderState();
    }

    @Override
    public void extractRenderState(MagmaMonitor monitor, MagmaMonitorRenderState state, float partialTicks) {
        super.extractRenderState(monitor, state, partialTicks);
        state.idleAnimationState.copyFrom(monitor.idleAnimationState);
        state.attackAnimationState.copyFrom(monitor.attackAnimationState);
        state.breathAnimationState.copyFrom(monitor.breathAnimationState);
        state.breathingFire = monitor.isBreathingFire();
    }

    @Override
    public Identifier getTextureLocation(MagmaMonitorRenderState state) {
        return TEXTURE;
    }
}
