package net.mavenmc.healthbar.client.mixin;

import net.mavenmc.healthbar.client.BarData;
import net.mavenmc.healthbar.client.BarDataHolder;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Gives every living entity's render state room for its health bar data. Needed because render states are filled
 * and drawn in two separate steps and vanilla keeps no health in them; a field on the state avoids a lookup map per
 * frame. No behaviour of vanilla is changed.
 */
@Mixin(LivingEntityRenderState.class)
public abstract class LivingEntityRenderStateMixin implements BarDataHolder {
    @Unique
    private final BarData trueHealthbar$data = new BarData();

    @Override
    public BarData trueHealthbar$data() {
        return trueHealthbar$data;
    }
}
