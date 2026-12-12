package net.mavenmc.enchanting.client.table;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mavenmc.enchanting.table.TableItemsHolder;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.client.renderer.blockentity.state.EnchantTableRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The vanilla enchanting table renderer (book) plus the item and lapis kept in the table, slowly circling above
 * it (spec 3.2, after Easy Magic). Extends the vanilla renderer so the book stays exactly as in vanilla.
 */
public final class FloatingItemsRenderer extends EnchantTableRenderer {
    /** Vanilla state plus the two kept stacks. */
    public static final class State extends EnchantTableRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        final ItemStackRenderState lapis = new ItemStackRenderState();
        boolean hasItem;
        boolean hasLapis;
        float age;
    }

    private static final float RADIUS = 0.42F;
    private static final float HEIGHT = 1.05F;

    private final ItemModelResolver items;

    public FloatingItemsRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
        this.items = context.itemModelResolver();
    }

    @Override
    public EnchantTableRenderState createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EnchantingTableBlockEntity table, EnchantTableRenderState vanilla, float partialTick,
                                   Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay crumbling) {
        super.extractRenderState(table, vanilla, partialTick, cameraPos, crumbling);
        if (!(vanilla instanceof State state)) {
            return;
        }
        ItemStack item = ItemStack.EMPTY;
        ItemStack lapis = ItemStack.EMPTY;
        if (table instanceof TableItemsHolder holder) {
            item = holder.trueEnchanting$items().getItem(0);
            lapis = holder.trueEnchanting$items().getItem(1);
        }
        int seed = (int) table.getBlockPos().asLong();
        state.hasItem = !item.isEmpty();
        state.hasLapis = !lapis.isEmpty();
        if (state.hasItem) {
            items.updateForTopItem(state.item, item, ItemDisplayContext.GROUND, table.getLevel(), null, seed);
        }
        if (state.hasLapis) {
            items.updateForTopItem(state.lapis, lapis, ItemDisplayContext.GROUND, table.getLevel(), null, seed + 1);
        }
        state.age = table.time + partialTick;
    }

    @Override
    public void submit(EnchantTableRenderState vanilla, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(vanilla, poseStack, collector, camera);
        if (!(vanilla instanceof State state)) {
            return;
        }
        if (state.hasItem) {
            floating(state, state.item, 0.0F, poseStack, collector);
        }
        if (state.hasLapis) {
            floating(state, state.lapis, 180.0F, poseStack, collector);
        }
    }

    private static void floating(State state, ItemStackRenderState item, float offset, PoseStack poseStack, SubmitNodeCollector collector) {
        float angle = state.age * 1.5F + offset;
        float bob = (float) Math.sin((state.age + offset) * 0.08F) * 0.05F;
        poseStack.pushPose();
        poseStack.translate(0.5F, HEIGHT + bob, 0.5F);
        poseStack.rotateDegrees(Axis.YP, angle);
        poseStack.translate(RADIUS, 0.0F, 0.0F);
        poseStack.rotateDegrees(Axis.YP, -angle * 2.0F);
        poseStack.scale(0.75F, 0.75F, 0.75F);
        item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
