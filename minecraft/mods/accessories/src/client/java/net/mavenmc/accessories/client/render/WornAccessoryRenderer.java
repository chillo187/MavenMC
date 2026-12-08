package net.mavenmc.accessories.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.client.TrinketRenderer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Draws one worn accessory with its Artifacts-style model (Trinkets calls it for every filled, visible slot).
 *
 * Per renderer: whether this kind of accessory is drawn for this player (client settings, helmet), the model for the
 * player (wide/slim arms, boots over armour), its texture and an optional full-bright overlay texture (lenses).
 */
final class WornAccessoryRenderer implements TrinketRenderer {
    private final Predicate<HumanoidRenderState> shown;
    private final Function<HumanoidRenderState, HumanoidModel<HumanoidRenderState>> model;
    private final Function<HumanoidRenderState, Identifier> texture;
    private final @Nullable Function<HumanoidRenderState, Identifier> glow;
    /** Reused pose-copying wrapper (no allocation per frame): rebuilt only when the player or accessory model changes. */
    private @Nullable CopyPoseModel worn;
    private @Nullable Object wornSource;
    private @Nullable Object wornModel;

    WornAccessoryRenderer(Predicate<HumanoidRenderState> shown,
            Function<HumanoidRenderState, HumanoidModel<HumanoidRenderState>> model,
            Function<HumanoidRenderState, Identifier> texture, @Nullable Function<HumanoidRenderState, Identifier> glow) {
        this.shown = shown;
        this.model = model;
        this.texture = texture;
        this.glow = glow;
    }

    static boolean slim(HumanoidRenderState state) {
        return state instanceof AvatarRenderState avatar && avatar.skin.model() == PlayerModelType.SLIM;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void submit(ItemStack stack, TrinketSlotAccess slot, EntityModel<? extends LivingEntityRenderState> entityModel,
            PoseStack poseStack, SubmitNodeCollector collector, int light, LivingEntityRenderState state,
            float netHeadYaw, float headPitch) {
        if (!(state instanceof HumanoidRenderState humanoid) || !(entityModel instanceof HumanoidModel<?> source)
                || humanoid.isInvisibleToPlayer || !shown.test(humanoid)) {
            return;
        }
        HumanoidModel<HumanoidRenderState> accessoryModel = model.apply(humanoid);
        if (worn == null || wornSource != source || wornModel != accessoryModel) {
            worn = new CopyPoseModel((HumanoidModel<HumanoidRenderState>) source, accessoryModel);
            wornSource = source;
            wornModel = accessoryModel;
        }
        CopyPoseModel worn = this.worn;
        poseStack.pushPose();
        collector.order(0).submitModel(worn, humanoid, poseStack, worn.renderType(texture.apply(humanoid)), light,
                OverlayTexture.NO_OVERLAY, 0);
        if (glow != null) {
            collector.order(1).submitModel(worn, humanoid, poseStack, worn.renderType(glow.apply(humanoid)), LightCoordsUtil.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, 0);
        }
        poseStack.popPose();
    }
}
