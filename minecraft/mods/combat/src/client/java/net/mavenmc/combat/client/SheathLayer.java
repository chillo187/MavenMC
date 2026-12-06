package net.mavenmc.combat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Optional;
import net.mavenmc.combat.network.CombatRulesPayload;
import net.mavenmc.combat.weapon.SheathedWeapons;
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
 * Draws the weapons in the weapon slot on the body (owner decision 2026-12-05): greatswords, longswords, spears,
 * tridents, bows and crossbows diagonally on the back, the others at the belt, blade down (the off-hand weapon of a dual pair at the
 * other hip). The item is drawn exactly as in the hand (third person display), held by a virtual hand on the body,
 * so every weapon keeps its own size and shape.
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
        if (minecraft.level == null) {
            return;
        }
        Entity entity = minecraft.level.getEntity(state.id);
        if (!(entity instanceof LivingEntity living)) {
            return;
        }
        SheathedWeapons sheathed = living.getAttached(SheathedWeapons.ATTACHMENT);
        if (sheathed == null || sheathed.isEmpty()) {
            return;
        }
        if (!sheathed.main().isEmpty() && net.mavenmc.combat.attack.SheathServer.isRanged(sheathed.main())) {
            // Bows and crossbows lie flat on the back like in an item frame (their hand display points them away).
            items.updateForLiving(mainState, sheathed.main(), ItemDisplayContext.FIXED, living);
            float scale = sheathed.main().is(LARGE_ON_BACK) ? SHEATH.largeScale : 1.0F;
            drawRanged(poseStack, collector, light, state, mainState, scale);
        } else if (!sheathed.main().isEmpty()) {
            items.updateForLiving(mainState, sheathed.main(), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, living);
            draw(poseStack, collector, light, state, mainState, sheath(minecraft, sheathed.main()), false);
        }
        if (!sheathed.off().isEmpty()) {
            // Same display as the main weapon, so the second weapon hangs the same way (blade down) at the other hip.
            items.updateForLiving(offState, sheathed.off(), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, living);
            draw(poseStack, collector, light, state, offState, sheath(minecraft, sheathed.off()), true);
        }
    }

    private static WeaponType.Sheath sheath(Minecraft minecraft, ItemStack stack) {
        if (net.mavenmc.combat.attack.SheathServer.isRanged(stack)) {
            return WeaponType.Sheath.BACK; // bows and crossbows diagonally on the back (owner request 2026-12-06)
        }
        CombatRulesPayload rules = AttackClient.rules();
        Optional<WeaponType> type = WeaponTypes.of(minecraft.level.registryAccess(), stack, rules != null && rules.weaponTypesByName())
                .map(holder -> holder.value());
        return type.map(WeaponType::sheath).orElse(WeaponType.Sheath.HIP);
    }

    /**
     * A virtual hand on the body holds the item. Body space: x to the player's left, y down, z backwards, 16 units
     * per block. A hand with its arm pointing backwards (x rotation +90°) holds a weapon blade down.
     */
    private void draw(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                      ItemStackRenderState item, WeaponType.Sheath sheath, boolean offHand) {
        poseStack.pushPose();
        getParentModel().body.translateAndRotate(poseStack);
        float side = offHand ? -1.0F : 1.0F;
        if (sheath == WeaponType.Sheath.BACK) {
            // Handle above the right shoulder, blade down across the back to the left hip; flat against the back.
            poseStack.translate(SHEATH.backX * side, SHEATH.backY, SHEATH.backZ);
            poseStack.rotateDegrees(Axis.ZP, SHEATH.backTilt);
            poseStack.rotateDegrees(Axis.YP, 90.0F);
            poseStack.rotateDegrees(Axis.XP, 90.0F);
        } else {
            // At the hip, blade down and a little backwards, flat against the leg.
            poseStack.translate(side * SHEATH.hipX, SHEATH.hipY, SHEATH.hipZ);
            poseStack.rotateDegrees(Axis.XP, SHEATH.hipTilt);
        }
        // The vanilla hand turn (ItemInHandLayer) before the item's own third person display.
        poseStack.rotateDegrees(Axis.XP, -90.0F);
        poseStack.rotateDegrees(Axis.YP, 180.0F);
        item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }

    /** A bow or crossbow flat against the back, string side out, a little tilted (item frame display). */
    private void drawRanged(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state,
                            ItemStackRenderState item, float size) {
        poseStack.pushPose();
        getParentModel().body.translateAndRotate(poseStack);
        poseStack.translate(0.0F, SHEATH.rangedY, SHEATH.rangedZ);
        poseStack.rotateDegrees(Axis.ZP, 180.0F + SHEATH.rangedTilt); // body space is upside down
        float scale = SHEATH.rangedScale * size;
        poseStack.scale(scale, scale, scale);
        item.submit(poseStack, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        poseStack.popPose();
    }

    /** Placement values (tuned on the animation bench). */
    static final class Placement {
        float backX = -0.2F;
        float backY = -0.1F; // owner 2026-12-06: a little higher than at first (-0.05), the tip reached the ground
        float backZ = 0.2F;
        float backTilt = -40.0F;
        float hipX = 0.32F;
        float hipY = 0.62F;
        float hipZ = 0.0F;
        float hipTilt = 110.0F;
        float rangedY = 0.35F;
        float rangedZ = 0.2F;
        float rangedTilt = 90.0F; // same diagonal as the greatsword: right shoulder to left hip
        float rangedScale = 0.8F;
        /** Items in the tag {@code true_combat:large_on_back} (longbows, owner 2026-12-06): 20 % larger. */
        float largeScale = 1.2F;
    }

    static final Placement SHEATH = new Placement();

    /** Ranged weapons drawn larger on the back (optional entries, e.g. True Weapons' longbows). */
    static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> LARGE_ON_BACK = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, net.minecraft.resources.Identifier.fromNamespaceAndPath(
                    net.mavenmc.combat.config.CombatConfig.MOD_ID, "large_on_back"));
}
