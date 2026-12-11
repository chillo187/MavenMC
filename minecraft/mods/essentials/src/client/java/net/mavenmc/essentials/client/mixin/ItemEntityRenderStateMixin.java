package net.mavenmc.essentials.client.mixin;

import net.mavenmc.essentials.client.beam.BeamState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Mixin justification: the render state carries the loot beam of the frame (package G3); vanilla has no free field. */
@Mixin(ItemEntityRenderState.class)
public abstract class ItemEntityRenderStateMixin implements BeamState {
    @Unique
    private int trueEssentials$colour;
    @Unique
    private float trueEssentials$time;
    @Unique
    private float trueEssentials$fade;
    @Unique
    private float trueEssentials$length;

    @Override
    public int trueEssentials$beamColour() {
        return trueEssentials$colour;
    }

    @Override
    public float trueEssentials$beamTime() {
        return trueEssentials$time;
    }

    @Override
    public float trueEssentials$beamFade() {
        return trueEssentials$fade;
    }

    @Override
    public float trueEssentials$beamLength() {
        return trueEssentials$length;
    }

    @Override
    public void trueEssentials$setBeam(int colour, float time, float fade, float length) {
        trueEssentials$colour = colour;
        trueEssentials$time = time;
        trueEssentials$fade = fade;
        trueEssentials$length = length;
    }
}
