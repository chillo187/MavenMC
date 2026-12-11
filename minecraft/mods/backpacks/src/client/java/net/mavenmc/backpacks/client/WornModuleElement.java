package net.mavenmc.backpacks.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import eu.pb4.trinkets.api.client.renderer.AttachmentSettings;
import eu.pb4.trinkets.api.client.renderer.element.TrinketRenderElement;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Trinkets render element {@code true_backpacks:worn_module} (M4): a worn quiver ({@code quiver}: Simple Quiver's model
 * on the back, arrows by fill level) or tool belt ({@code tool_belt}: gigaherz's belt at the hips, the first two tools
 * hanging at the sides). See {@link ModuleVisuals}.
 */
public record WornModuleElement(AttachmentSettings settings, String module) implements TrinketRenderElement {
    public static final MapCodec<WornModuleElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            AttachmentSettings.CODEC.forGetter(WornModuleElement::settings),
            Codec.STRING.fieldOf("module").forGetter(WornModuleElement::module)).apply(instance, WornModuleElement::new));

    @Override
    public MapCodec<? extends TrinketRenderElement> type() {
        return CODEC;
    }

    @Override
    public Baked bake(BakingContext context) {
        return (entity, stack, slot, level, renderContext, state) -> {
            boolean belt = "tool_belt".equals(module);
            ItemStackRenderState body = new ItemStackRenderState();
            renderContext.itemModelResolver().updateForLiving(body,
                    belt ? ModuleVisuals.beltModel() : ModuleVisuals.quiverModel(stack), ItemDisplayContext.NONE, entity);
            ItemStackRenderState[] tools = belt ? ModuleVisuals.tools(renderContext.itemModelResolver(), stack, entity) : null;
            renderContext.setupAttachedRenderer(settings.withResolvedModelPart(entity, slot), (pose, collector, light, overlay, outline) -> {
                body.submit(pose, collector, light, overlay, outline);
                if (tools != null) {
                    // The first two tools hang at the sides of the belt, scaled down (like in Tool Belt).
                    ModuleVisuals.ToolSubmitter submit = tool -> tool.submit(pose, collector, light, overlay, outline);
                    ModuleVisuals.submitTool(pose, submit, tools[0], 0.31F, -0.36F, 0.0F, 1, 0.45F);
                    ModuleVisuals.submitTool(pose, submit, tools[1], -0.31F, -0.36F, 0.0F, -1, 0.45F);
                }
            });
        };
    }
}
