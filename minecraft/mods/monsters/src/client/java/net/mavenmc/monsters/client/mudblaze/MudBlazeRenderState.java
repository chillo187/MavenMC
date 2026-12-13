package net.mavenmc.monsters.client.mudblaze;

import net.mavenmc.monsters.mudblaze.MudBlaze;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Render state of the Mud Blaze: which flower it wears and that flower's vanilla block model. */
public class MudBlazeRenderState extends LivingEntityRenderState {
    public MudBlaze.Flower flower = MudBlaze.Flower.POPPY;
    public final BlockModelRenderState flowerBlock = new BlockModelRenderState();
}
