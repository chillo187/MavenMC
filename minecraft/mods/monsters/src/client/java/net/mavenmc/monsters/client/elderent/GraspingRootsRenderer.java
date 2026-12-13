package net.mavenmc.monsters.client.elderent;

import net.mavenmc.monsters.TrueMonsters;
import net.mavenmc.monsters.elderent.GraspingRoots;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/** Renders the grasping roots: they rise out of the ground within 0.3 s and sink back in the last 0.4 s. */
public class GraspingRootsRenderer extends MobRenderer<GraspingRoots, GraspingRootsRenderState, GraspingRootsModel> {
    private static final Identifier TEXTURE = TrueMonsters.id("textures/entity/grasping_roots/grasping_roots.png");

    public GraspingRootsRenderer(EntityRendererProvider.Context context) {
        super(context, new GraspingRootsModel(context.bakeLayer(GraspingRootsModel.LAYER)), 0.0F);
    }

    @Override
    public GraspingRootsRenderState createRenderState() {
        return new GraspingRootsRenderState();
    }

    @Override
    public void extractRenderState(GraspingRoots roots, GraspingRootsRenderState state, float partialTicks) {
        super.extractRenderState(roots, state, partialTicks);
        float age = roots.age() + partialTicks;
        state.rise = Mth.clamp(Math.min(age / 6.0F, (GraspingRoots.GRIP_TICKS - age) / 8.0F), 0.0F, 1.0F);
    }

    @Override
    public Identifier getTextureLocation(GraspingRootsRenderState state) {
        return TEXTURE;
    }
}
