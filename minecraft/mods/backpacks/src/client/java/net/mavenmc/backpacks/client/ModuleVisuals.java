package net.mavenmc.backpacks.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.mavenmc.backpacks.BackpackDesign;
import net.mavenmc.backpacks.BackpackModule;
import net.mavenmc.backpacks.ModuleItem;
import net.mavenmc.backpacks.Quiver;
import net.mavenmc.backpacks.TrueBackpacks;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * What quiver and tool belt look like on a player (M4): the quiver model of Simple Quiver (MIT) with 0–3 arrows by fill
 * level, gigaherz's Tool Belt belt (BSD-3) with its first two tools at the sides – worn alone, or installed in the
 * worn backpack (quiver at its side, tools left and right of it). The eye button hides the tools and arrows.
 */
final class ModuleVisuals {
    /** Model bounds per design (minX, maxX, minY, maxY, minZ, maxZ in model units), from the backpack models. */
    private static final float[][] BOUNDS = {
        {1, 15, 0, 15, 2, 10}, // leather
        {1.625F, 14.375F, 1.25F, 13.75F, 4.25F, 12}, // vintage
        {3, 13, 2.5F, 12.5F, 4.5F, 12}, // cardboard box
        {3, 13, 1.72F, 13.28F, 2, 12}, // bamboo
        {4.975F, 11.025F, 2.5F, 12.5F, 6.225F, 12}, // sheep plush
        {4.25F, 11.75F, 1.875F, 13.125F, 4.5F, 12}, // honey jar
        {3.625F, 12.375F, 0.94F, 14.06F, 3.25F, 12}, // trash can
        {3, 13, 1.875F, 13.125F, 7, 12}, // turtle shell
        {4.25F, 11.75F, 3.75F, 11.25F, 5.125F, 12}, // mini chest
        {3.375F, 12.625F, 1.75F, 13.25F, 5.81F, 12}, // wandering bag
        {3.5F, 12.5F, 1.25F, 13.75F, 5.625F, 12}, // piglin pack
        {4.25F, 11.75F, 0, 15, 4.5F, 12}, // rocket (body without the flames)
        {3.625F, 12.375F, 2.5F, 12.5F, 2.31F, 12}, // end crystal
        {1, 15, 0, 15, 2, 10}, // diamond
        {1, 15, 0, 15, 2, 10}, // netherite
    };
    /** Centre of the worn quiver model (model units), for moving it to the backpack's side. */
    private static final float QUIVER_X = 8;
    private static final float QUIVER_Y = 8;
    private static final float QUIVER_Z = 4.5F;

    private static final ItemStack[] QUIVER_MODELS = new ItemStack[4];
    private static ItemStack beltModel;

    private ModuleVisuals() {
    }

    private static ItemStack model(String id) {
        ItemStack stack = new ItemStack(Quiver.item());
        stack.set(DataComponents.ITEM_MODEL, TrueBackpacks.id(id));
        return stack;
    }

    static ItemStack quiverModel(ItemStack quiver) {
        if (QUIVER_MODELS[0] == null) {
            for (int i = 0; i < QUIVER_MODELS.length; i++) {
                QUIVER_MODELS[i] = model("quiver_worn_" + i);
            }
        }
        return QUIVER_MODELS[arrowsShown(quiver)];
    }

    static ItemStack beltModel() {
        if (beltModel == null) {
            beltModel = model("tool_belt_worn");
        }
        return beltModel;
    }

    /** Arrows shown: none when empty or hidden, then one, two, three at a third and two thirds (Simple Quiver). */
    static int arrowsShown(ItemStack quiver) {
        if (ModuleItem.hidden(quiver)) {
            return 0;
        }
        float filled = ModuleItem.count(quiver) / (float) ModuleItem.capacity(quiver);
        return filled <= 0 ? 0 : filled < 0.33F ? 1 : filled < 0.66F ? 2 : 3;
    }

    /** The first two tools of a belt (left, right), empty when hidden. */
    static ItemStackRenderState[] tools(ItemModelResolver resolver, ItemStack belt, LivingEntity entity) {
        ItemStackRenderState left = new ItemStackRenderState();
        ItemStackRenderState right = new ItemStackRenderState();
        if (!ModuleItem.hidden(belt)) {
            NonNullList<ItemStack> tools = ModuleItem.contents(belt);
            resolver.updateForLiving(left, tools.get(0), ItemDisplayContext.FIXED, entity);
            resolver.updateForLiving(right, tools.get(1), ItemDisplayContext.FIXED, entity);
        }
        return new ItemStackRenderState[] {left, right};
    }

    /** Draws one tool flat against a side, head up, scaled down. {@code side} is 1 (left) or -1 (right). */
    static void submitTool(PoseStack pose, ToolSubmitter submit, ItemStackRenderState tool,
                           float x, float y, float z, int side, float scale) {
        if (tool.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(x, y, z);
        pose.rotateDegrees(Axis.YP, side * 90.0F);
        pose.rotateDegrees(Axis.ZP, 135.0F);
        pose.scale(scale, scale, scale);
        submit.submit(tool);
        pose.popPose();
    }

    /** Submits one render state at the current pose (lambda over the Trinkets submit arguments). */
    interface ToolSubmitter {
        void submit(ItemStackRenderState state);
    }

    /** Modules installed in a worn backpack, ready to draw. */
    record Installed(ItemStackRenderState quiver, ItemStackRenderState[] tools, float[] bounds) {
        boolean any() {
            return quiver != null || tools != null;
        }
    }

    static Installed installed(ItemModelResolver resolver, ItemStack backpack, BackpackDesign design, LivingEntity entity) {
        ItemStackRenderState quiver = null;
        ItemStackRenderState[] tools = null;
        if (BackpackModule.active(backpack, BackpackModule.QUIVER)) {
            quiver = new ItemStackRenderState();
            resolver.updateForLiving(quiver, quiverModel(BackpackModule.installed(backpack, BackpackModule.QUIVER)),
                    ItemDisplayContext.NONE, entity);
        }
        if (BackpackModule.active(backpack, BackpackModule.TOOL_BELT)) {
            tools = tools(resolver, BackpackModule.installed(backpack, BackpackModule.TOOL_BELT), entity);
        }
        return new Installed(quiver, tools, BOUNDS[design.ordinal()]);
    }

    /**
     * Draws installed modules around a backpack drawn at the current pose (backpack model units: {@code v / 16 - 0.5}):
     * the quiver upright at the right side, the first two tools flat against the left and right sides.
     */
    static void submitInstalled(PoseStack pose, Installed installed, ToolSubmitter submit) {
        float[] b = installed.bounds();
        float centreY = (b[2] + b[3]) / 2 / 16 - 0.5F;
        float centreZ = (b[4] + b[5]) / 2 / 16 - 0.5F;
        float left = (b[1] - 8) / 16 + 0.03F;
        float right = (b[0] - 8) / 16 - 0.03F;
        if (installed.quiver() != null) {
            pose.pushPose();
            // Upright beside the backpack: the worn model leans by 30 degrees, so it is turned back around its centre.
            pose.translate(right - 0.095F, centreY + 0.05F, centreZ);
            pose.rotateDegrees(Axis.ZP, -30.0F);
            pose.translate(-(QUIVER_X / 16 - 0.5F), -(QUIVER_Y / 16 - 0.5F), -(QUIVER_Z / 16 - 0.5F));
            submit.submit(installed.quiver());
            pose.popPose();
        }
        if (installed.tools() != null) {
            submitTool(pose, submit, installed.tools()[0], left, centreY - 0.08F, centreZ, 1, 0.5F);
            submitTool(pose, submit, installed.tools()[1], right, centreY - 0.08F,
                    centreZ + (installed.quiver() != null ? -0.12F : 0), -1, 0.5F);
        }
    }
}
