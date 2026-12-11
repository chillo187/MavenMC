package net.mavenmc.backpacks.client;

import com.mojang.math.Axis;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import eu.pb4.trinkets.api.client.renderer.AttachmentSettings;
import eu.pb4.trinkets.api.client.renderer.element.TrinketRenderElement;
import net.mavenmc.backpacks.BackpackDesign;
import net.mavenmc.backpacks.BackpackItems;
import net.mavenmc.backpacks.TrueBackpacks;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Trinkets render element {@code true_backpacks:spinning_crystal}: the worn End Crystal backpack, animated like in
 * Backpacked (owner request 2026-12-09) – the base plate stays, crystal and frame bob up and down (period of one
 * second), the frame spins around the vertical axis while tilted like the vanilla End Crystal. Items, the GUI and the
 * placed block use the still model {@code end_crystal_backpack}; this element draws its three parts instead.
 */
public record SpinningCrystalElement(AttachmentSettings settings) implements TrinketRenderElement {
    public static final MapCodec<SpinningCrystalElement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            AttachmentSettings.CODEC.forGetter(SpinningCrystalElement::settings)).apply(instance, SpinningCrystalElement::new));

    /** Centre of crystal and frame in model units (written by the model conversion, see the model files). */
    private static final float PIVOT_X = 8.0F / 16.0F - 0.5F;
    private static final float PIVOT_Y = 7.5F / 16.0F - 0.5F;
    private static final float PIVOT_Z = 5.4375F / 16.0F - 0.5F;
    private static final float BOB = 0.06F;
    private static final float SPIN_PER_TICK = 3.0F;

    private static ItemStack base;
    private static ItemStack inner;
    private static ItemStack frame;

    private static ItemStack part(String suffix) {
        ItemStack stack = new ItemStack(BackpackItems.get(BackpackDesign.END_CRYSTAL));
        stack.set(DataComponents.ITEM_MODEL, TrueBackpacks.id("end_crystal_backpack_" + suffix));
        return stack;
    }

    @Override
    public MapCodec<? extends TrinketRenderElement> type() {
        return CODEC;
    }

    @Override
    public Baked bake(BakingContext context) {
        return (entity, stack, slot, level, renderContext, state) -> {
            if (base == null) {
                base = part("base");
                inner = part("inner");
                frame = part("frame");
            }
            ItemStackRenderState baseState = new ItemStackRenderState();
            ItemStackRenderState innerState = new ItemStackRenderState();
            ItemStackRenderState frameState = new ItemStackRenderState();
            renderContext.itemModelResolver().updateForLiving(baseState, base, ItemDisplayContext.NONE, entity);
            renderContext.itemModelResolver().updateForLiving(innerState, inner, ItemDisplayContext.NONE, entity);
            renderContext.itemModelResolver().updateForLiving(frameState, frame, ItemDisplayContext.NONE, entity);
            float age = state.ageInTicks;
            float bob = Mth.sin(age * Mth.TWO_PI / 20.0F) * BOB;
            float spin = age * SPIN_PER_TICK % 360.0F;
            ModuleVisuals.Installed installed = ModuleVisuals.installed(renderContext.itemModelResolver(), stack,
                    BackpackDesign.END_CRYSTAL, entity);
            renderContext.setupAttachedRenderer(settings.withResolvedModelPart(entity, slot), (pose, collector, light, overlay, outline) -> {
                baseState.submit(pose, collector, light, overlay, outline);
                if (installed.any()) {
                    ModuleVisuals.submitInstalled(pose, installed, s -> s.submit(pose, collector, light, overlay, outline));
                }
                pose.pushPose();
                pose.translate(0.0F, bob, 0.0F);
                innerState.submit(pose, collector, light, overlay, outline);
                pose.translate(PIVOT_X, PIVOT_Y, PIVOT_Z);
                pose.rotateDegrees(Axis.YP, spin);
                pose.rotateDegrees(Axis.XP, 45.0F);
                pose.rotateDegrees(Axis.ZP, 30.0F);
                pose.translate(-PIVOT_X, -PIVOT_Y, -PIVOT_Z);
                frameState.submit(pose, collector, light, overlay, outline);
                pose.popPose();
            });
        };
    }
}
