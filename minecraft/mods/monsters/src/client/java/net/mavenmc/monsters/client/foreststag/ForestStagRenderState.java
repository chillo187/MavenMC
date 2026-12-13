package net.mavenmc.monsters.client.foreststag;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Forest Stag: its animation states and whether it charges with lowered antlers, whether it is the female variant. */
public class ForestStagRenderState extends LivingEntityRenderState {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState grazeAnimationState = new AnimationState();
    public final AnimationState stompAnimationState = new AnimationState();
    public final AnimationState ramAnimationState = new AnimationState();
    public boolean charging;
    public boolean female;
}
