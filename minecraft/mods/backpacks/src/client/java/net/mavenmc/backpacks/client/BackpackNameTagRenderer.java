package net.mavenmc.backpacks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mavenmc.backpacks.BackpackBlock;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.mavenmc.backpacks.BackpackBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Extras of a placed backpack; the model itself stays a normal block model.
 * <ul>
 *   <li>Name tag (owner decision 2026-12-09): the custom name like a vanilla name tag, only while the player looks at
 *       the backpack.</li>
 *   <li>Tools (owner 2026-12-11): the first two tools of an installed tool belt left and right of the backpack, as on
 *       the worn backpack. Only backpacks with a tool belt draw anything.</li>
 * </ul>
 */
public final class BackpackNameTagRenderer implements BlockEntityRenderer<BackpackBlockEntity, BackpackNameTagRenderer.State> {
    /** Name tag position relative to the block; vanilla adds another half block above it. */
    private static final Vec3 ATTACHMENT = new Vec3(0.5, 0.7, 0.5);

    /** Render state: the name, or null when nothing is shown. */
    public static final class State extends BlockEntityRenderState {
        Component name;
        final ItemStackRenderState left = new ItemStackRenderState();
        final ItemStackRenderState right = new ItemStackRenderState();
        boolean tools;
        float facing;
        float[] bounds;
    }

    private final ItemModelResolver items;

    public BackpackNameTagRenderer(ItemModelResolver items) {
        this.items = items;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BackpackBlockEntity backpack, State state, float partialTick, Vec3 cameraPos,
                                   ModelFeatureRenderer.CrumblingOverlay crumbling) {
        BlockEntityRenderer.super.extractRenderState(backpack, state, partialTick, cameraPos, crumbling);
        HitResult target = Minecraft.getInstance().hitResult;
        boolean lookedAt = target instanceof BlockHitResult hit && target.getType() == HitResult.Type.BLOCK
                && hit.getBlockPos().equals(backpack.getBlockPos());
        state.name = lookedAt ? backpack.customName() : null;
        java.util.List<ItemStack> tools = backpack.shownTools();
        state.tools = !tools.isEmpty() && backpack.getBlockState().getBlock() instanceof BackpackBlock block;
        if (state.tools) {
            BackpackBlock block = (BackpackBlock) backpack.getBlockState().getBlock();
            int seed = (int) backpack.getBlockPos().asLong();
            items.updateForTopItem(state.left, tools.get(0), ItemDisplayContext.FIXED, backpack.getLevel(), null, seed);
            items.updateForTopItem(state.right, tools.get(1), ItemDisplayContext.FIXED, backpack.getLevel(), null, seed + 1);
            state.bounds = ModuleVisuals.bounds(block.design());
            // Same turn as the blockstate's "y" rotation of the model.
            state.facing = switch (backpack.getBlockState().getValue(BackpackBlock.FACING)) {
                case EAST -> 90.0F;
                case SOUTH -> 180.0F;
                case WEST -> 270.0F;
                default -> 0.0F;
            };
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.name != null) {
            collector.submitNameTag(poseStack, ATTACHMENT, 0, state.name, true, state.lightCoords, camera);
        }
        if (state.tools) {
            poseStack.pushPose();
            poseStack.translate(0.5F, 0.5F, 0.5F);
            poseStack.rotateDegrees(Axis.YP, -state.facing);
            ModuleVisuals.submitInstalled(poseStack, new ModuleVisuals.Installed(
                    new ItemStackRenderState[] {state.left, state.right}, state.bounds),
                    s -> s.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0));
            poseStack.popPose();
        }
    }
}
