package net.mavenmc.combat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Optional;
import net.mavenmc.combat.network.CombatRulesPayload;
import net.mavenmc.combat.weapon.WeaponType;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws sheathed weapons in travel mode: greatswords, longswords and spears diagonally on the back, swords, daggers
 * and katanas at the belt (the off-hand weapon of a dual pair at the other side). The hands show nothing meanwhile
 * (ItemInHandLayerMixin).
 */
public final class SheathLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final ItemModelResolver items;
    private final ItemStackRenderState mainState = new ItemStackRenderState();
    private final ItemStackRenderState offState = new ItemStackRenderState();

    public SheathLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, ItemModelResolver items) {
        super(parent);
        this.items = items;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !CombatModeClient.sheathed(state.id)) {
            return;
        }
        Entity entity = minecraft.level.getEntity(state.id);
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        CombatRulesPayload rules = AttackClient.rules();
        boolean byName = rules != null && rules.weaponTypesByName();
        ItemStack main = living.getMainHandItem();
        Optional<WeaponType> mainType = main.isEmpty() ? Optional.empty()
                : WeaponTypes.of(minecraft.level.registryAccess(), main, byName).map(holder -> holder.value());
        if (mainType.isPresent()) {
            items.updateForLiving(mainState, main, ItemDisplayContext.FIXED, living);
            draw(poseStack, collector, light, state, mainState, mainType.get().sheath(), false);
        }
        ItemStack off = living.getOffhandItem();
        if (!off.isEmpty()) {
            Optional<WeaponType> offType = WeaponTypes.of(minecraft.level.registryAccess(), off, byName).map(holder -> holder.value());
            if (offType.isPresent()) {
                items.updateForLiving(offState, off, ItemDisplayContext.FIXED, living);
                draw(poseStack, collector, light, state, offState, offType.get().sheath(), true);
            }
        }
    }

    private void draw(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                      ItemStackRenderState item, WeaponType.Sheath sheath, boolean otherSide) {
        poseStack.pushPose();
        getParentModel().body.translateAndRotate(poseStack);
        // Body space: x to the player's left, y down, z backwards, 1/16 per pixel; the item is a flat sprite in its
        // xy plane (FIXED display), blade towards the top right.
        if (sheath == WeaponType.Sheath.BACK) {
            poseStack.translate(otherSide ? 0.1 : -0.05, 0.38, 0.19);
            poseStack.rotateDegrees(Axis.ZP, otherSide ? 90.0F : 0.0F);
            poseStack.scale(1.1F, 1.1F, 1.1F);
        } else {
            float side = otherSide ? -1.0F : 1.0F;
            poseStack.translate(side * 0.31, 0.66, 0.02);
            poseStack.rotateDegrees(Axis.YP, 90.0F);
            poseStack.rotateDegrees(Axis.ZP, side > 0 ? 160.0F : -20.0F);
            poseStack.scale(0.8F, 0.8F, 0.8F);
        }
        item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }
}
