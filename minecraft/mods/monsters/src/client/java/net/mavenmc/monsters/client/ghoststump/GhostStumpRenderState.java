package net.mavenmc.monsters.client.ghoststump;

import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.AnimationState;

/** Render state of the Ghost Stump: animation states, whether it is awake, the daisy block on its head. */
public class GhostStumpRenderState extends LivingEntityRenderState {
    public final AnimationState idleAnimationState = new AnimationState();
    public final AnimationState swingAnimationState = new AnimationState();
    public final AnimationState rootsAnimationState = new AnimationState();
    public final BlockModelRenderState flowerBlock = new BlockModelRenderState();
    public boolean awake;
}
