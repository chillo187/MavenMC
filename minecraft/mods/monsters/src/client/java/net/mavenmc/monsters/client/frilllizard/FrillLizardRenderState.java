package net.mavenmc.monsters.client.frilllizard;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Frill Lizard: animation states, how fast it runs, whether it wears a saddle. */
public class FrillLizardRenderState extends LivingEntityRenderState {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState spitAnimationState = new AnimationState();
    /** 0 standing or strolling (neck up, fan open) to 1 running (neck flat forward, fan folded back). */
    public float run;
    public boolean saddled;
}
