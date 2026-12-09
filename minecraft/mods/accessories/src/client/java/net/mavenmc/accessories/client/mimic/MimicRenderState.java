package net.mavenmc.accessories.client.mimic;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.resources.model.sprite.SpriteId;

/** Ported from Artifacts (MIT, Copyright (c) 2019 Wouter Pauwels), S4 Mimic. */
public class MimicRenderState extends LivingEntityRenderState {
    public float ticksInAir;
    public SpriteId chestMaterial;
}
