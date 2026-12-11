package net.mavenmc.backpacks.client;

import com.mojang.math.Axis;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import eu.pb4.trinkets.api.client.renderer.AttachmentSettings;
import eu.pb4.trinkets.api.client.renderer.element.TrinketRenderElement;
import net.mavenmc.backpacks.ModuleItem;
import net.mavenmc.backpacks.Quiver;
import net.mavenmc.backpacks.TrueBackpacks;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Trinkets render element {@code true_backpacks:worn_module} (M4): a worn quiver or tool belt.
 * <ul>
 *   <li>{@code quiver}: Simple Quiver's quiver model (MIT) on the back, with 0–3 arrows by fill level like Simple
 *       Quiver (any arrows, a third, two thirds).</li>
 *   <li>{@code tool_belt}: gigaherz's Tool Belt belt (BSD-3) at the hips, with its first two tools hanging at the
 *       sides, scaled down, like in Tool Belt.</li>
 * </ul>
 */
public record WornModuleElement(AttachmentSettings settings, String module) implements TrinketRenderElement {
    public static final MapCodec<WornModuleElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            AttachmentSettings.CODEC.forGetter(WornModuleElement::settings),
            Codec.STRING.fieldOf("module").forGetter(WornModuleElement::module)).apply(instance, WornModuleElement::new));

    private static final ItemStack[] QUIVER_MODELS = new ItemStack[4];
    private static ItemStack beltModel;

    private static ItemStack model(String id) {
        ItemStack stack = new ItemStack(Quiver.item());
        stack.set(DataComponents.ITEM_MODEL, TrueBackpacks.id(id));
        return stack;
    }

    /** Arrows shown on the quiver: none when empty, then one, two, three at a third and two thirds (Simple Quiver). */
    static int arrowsShown(ItemStack quiver) {
        float filled = ModuleItem.count(quiver) / (float) ModuleItem.capacity(quiver);
        return filled <= 0 ? 0 : filled < 0.33F ? 1 : filled < 0.66F ? 2 : 3;
    }

    @Override
    public MapCodec<? extends TrinketRenderElement> type() {
        return CODEC;
    }

    @Override
    public Baked bake(BakingContext context) {
        return (entity, stack, slot, level, renderContext, state) -> {
            if (beltModel == null) {
                for (int i = 0; i < QUIVER_MODELS.length; i++) {
                    QUIVER_MODELS[i] = model("quiver_worn_" + i);
                }
                beltModel = model("tool_belt_worn");
            }
            boolean belt = "tool_belt".equals(module);
            ItemStackRenderState body = new ItemStackRenderState();
            renderContext.itemModelResolver().updateForLiving(body,
                    belt ? beltModel : QUIVER_MODELS[arrowsShown(stack)], ItemDisplayContext.NONE, entity);
            ItemStackRenderState left = new ItemStackRenderState();
            ItemStackRenderState right = new ItemStackRenderState();
            if (belt) {
                NonNullList<ItemStack> tools = ModuleItem.contents(stack);
                renderContext.itemModelResolver().updateForLiving(left, tools.get(0), ItemDisplayContext.FIXED, entity);
                renderContext.itemModelResolver().updateForLiving(right, tools.get(1), ItemDisplayContext.FIXED, entity);
            }
            renderContext.setupAttachedRenderer(settings.withResolvedModelPart(entity, slot), (pose, collector, light, overlay, outline) -> {
                body.submit(pose, collector, light, overlay, outline);
                // The first two tools hang at the sides of the belt, scaled down (like in Tool Belt).
                for (int side = -1; side <= 1; side += 2) {
                    ItemStackRenderState tool = side > 0 ? left : right;
                    if (!belt || tool.isEmpty()) {
                        continue;
                    }
                    pose.pushPose();
                    pose.translate(side * 0.31F, -0.36F, 0.0F);
                    pose.rotateDegrees(Axis.YP, side * 90.0F);
                    pose.rotateDegrees(Axis.ZP, 135.0F);
                    pose.scale(0.45F, 0.45F, 0.45F);
                    tool.submit(pose, collector, light, overlay, outline);
                    pose.popPose();
                }
            });
        };
    }
}
