package net.mavenmc.healthbar.client;

/** Implemented by {@code LivingEntityRenderState} through a mixin: the per-frame bar data of the entity. */
public interface BarDataHolder {
    BarData trueHealthbar$data();
}
