package net.mavenmc.essentials.client.mixin;

import net.mavenmc.essentials.client.gameplay.LootBeamState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Mixin justification: the render state carries the loot beam colour (package G3); vanilla has no free field. */
@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements LootBeamState {
    @Unique
    private int trueEssentials$beamColor;

    @Override
    public int trueEssentials$beamColor() {
        return trueEssentials$beamColor;
    }

    @Override
    public void trueEssentials$setBeamColor(int color) {
        trueEssentials$beamColor = color;
    }
}
