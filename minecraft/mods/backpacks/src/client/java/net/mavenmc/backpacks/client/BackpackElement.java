package net.mavenmc.backpacks.client;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import eu.pb4.trinkets.api.client.renderer.AttachmentSettings;
import eu.pb4.trinkets.api.client.renderer.element.TrinketRenderElement;
import net.mavenmc.backpacks.BackpackItem;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Trinkets render element {@code true_backpacks:backpack} (M4): the worn backpack like the plain {@code item} element,
 * plus the modules installed in it – the quiver at its side and the tool belt's first two tools left and right
 * ({@link ModuleVisuals}).
 */
public record BackpackElement(AttachmentSettings settings) implements TrinketRenderElement {
    public static final MapCodec<BackpackElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            AttachmentSettings.CODEC.forGetter(BackpackElement::settings)).apply(instance, BackpackElement::new));

    @Override
    public MapCodec<? extends TrinketRenderElement> type() {
        return CODEC;
    }

    @Override
    public Baked bake(BakingContext context) {
        return (entity, stack, slot, level, renderContext, state) -> {
            ItemStackRenderState backpack = new ItemStackRenderState();
            renderContext.itemModelResolver().updateForLiving(backpack, stack, ItemDisplayContext.NONE, entity);
            ModuleVisuals.Installed installed = stack.getItem() instanceof BackpackItem item
                    ? ModuleVisuals.installed(renderContext.itemModelResolver(), stack, item.design(), entity) : null;
            renderContext.setupAttachedRenderer(settings.withResolvedModelPart(entity, slot), (pose, collector, light, overlay, outline) -> {
                backpack.submit(pose, collector, light, overlay, outline);
                if (installed != null && installed.any()) {
                    ModuleVisuals.submitInstalled(pose, installed, s -> s.submit(pose, collector, light, overlay, outline));
                }
            });
        };
    }
}
