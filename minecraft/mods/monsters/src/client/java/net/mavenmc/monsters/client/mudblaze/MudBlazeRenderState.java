package net.mavenmc.monsters.client.mudblaze;

import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Render state of the Mud Blaze: the vanilla poppy on its head (block model, like the iron golem's flower). */
public class MudBlazeRenderState extends LivingEntityRenderState {
    public final BlockModelRenderState poppy = new BlockModelRenderState();
}
