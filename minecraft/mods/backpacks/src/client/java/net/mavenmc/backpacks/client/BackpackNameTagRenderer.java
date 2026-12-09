package net.mavenmc.backpacks.client;

import com.mojang.blaze3d.vertex.PoseStack;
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
 * Name tag above a placed backpack (owner decision 2026-12-09): shows the backpack's custom name like a vanilla name
 * tag, only while the player looks at the backpack. The model itself stays a normal block model.
 */
public final class BackpackNameTagRenderer implements BlockEntityRenderer<BackpackBlockEntity, BackpackNameTagRenderer.State> {
    /** Name tag position relative to the block (the backpack is 15 pixels high). */
    private static final Vec3 ATTACHMENT = new Vec3(0.5, 15.0 / 16.0 + 0.25, 0.5);

    /** Render state: the name, or null when nothing is shown. */
    public static final class State extends BlockEntityRenderState {
        Component name;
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
    }

    /** Counters for the client game test. */
    public static int extracted;
    public static int submitted;

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        extracted++;
        if (state.name != null) {
            submitted++;
            collector.submitNameTag(poseStack, ATTACHMENT, 0, state.name, true, state.lightCoords, camera);
        }
    }
}
