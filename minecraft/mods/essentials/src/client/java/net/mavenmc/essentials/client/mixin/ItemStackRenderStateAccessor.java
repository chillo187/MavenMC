package net.mavenmc.essentials.client.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Mixin justification: the loot beam colour "by item" reads the tint of an item's model layers, which are private. */
@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateAccessor {
    @Accessor("layers")
    ItemStackRenderState.LayerRenderState[] trueEssentials$layers();

    @Accessor("activeLayerCount")
    int trueEssentials$activeLayerCount();
}
