package net.mavenmc.weapons.client.dummy;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

public class TrainingDummyRenderState extends LivingEntityRenderState {
    /** Entity id, to find its damage numbers. */
    public int entityId;
    /** Remaining hurt time in ticks (10 → 0) for the wobble. */
    public float wobble;
}
