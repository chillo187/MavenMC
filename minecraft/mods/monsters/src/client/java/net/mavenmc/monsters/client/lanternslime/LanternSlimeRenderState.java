package net.mavenmc.monsters.client.lanternslime;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Lantern Slime: its animation states. */
public class LanternSlimeRenderState extends LivingEntityRenderState {
    public final AnimationState hoverAnimationState = new AnimationState();
    public final AnimationState bumpAnimationState = new AnimationState();
}
