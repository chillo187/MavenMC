package net.mavenmc.monsters.client.rootbiter;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.rootbiter.RootBiter;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Renders the Root Biter with its texture read from the owner's concept sheet. It sinks into the ground while it digs
 * in, sits buried with only its tuft showing, disappears completely while it tunnels and rises out again.
 */
public class RootBiterRenderer extends MobRenderer<RootBiter, RootBiterRenderState, RootBiterModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/root_biter/root_biter.png");
    /** Tunnelling: deep enough that the tuft is under the ground too (13 px body + 8 px tuft). */
    private static final float TUNNEL_SINK = 21.5F / RootBiterModel.BURIED_DEPTH;

    public RootBiterRenderer(EntityRendererProvider.Context context) {
        super(context, new RootBiterModel(context.bakeLayer(RootBiterModel.LAYER)), 0.55F);
    }

    @Override
    public RootBiterRenderState createRenderState() {
        return new RootBiterRenderState();
    }

    @Override
    public void extractRenderState(RootBiter biter, RootBiterRenderState state, float partialTicks) {
        super.extractRenderState(biter, state, partialTicks);
        state.idleAnimationState.copyFrom(biter.idleAnimationState);
        state.biteAnimationState.copyFrom(biter.biteAnimationState);
        state.hiddenAnimationState.copyFrom(biter.hiddenAnimationState);
        state.sink = sink(biter, partialTicks);
    }

    static float sink(RootBiter biter, float partialTicks) {
        float t = biter.phaseTicks() + partialTicks;
        return switch (biter.phase()) {
            case UP -> 0.0F;
            case DIGGING -> Mth.clamp(t / RootBiter.DIG_TICKS, 0.0F, 1.0F);
            case BURIED -> 1.0F;
            case TUNNEL -> Mth.clamp(1.0F + t / 8.0F * (TUNNEL_SINK - 1.0F), 1.0F, TUNNEL_SINK);
            case RISING -> 1.0F - Mth.clamp(t / RootBiter.RISE_TICKS, 0.0F, 1.0F);
        };
    }

    /** No shadow while it is under the ground. */
    @Override
    protected float getShadowRadius(RootBiterRenderState state) {
        return super.getShadowRadius(state) * (1.0F - Mth.clamp(state.sink, 0.0F, 1.0F));
    }

    @Override
    public Identifier getTextureLocation(RootBiterRenderState state) {
        return TEXTURE;
    }
}
