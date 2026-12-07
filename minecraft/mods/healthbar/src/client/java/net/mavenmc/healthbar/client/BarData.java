package net.mavenmc.healthbar.client;

import net.mavenmc.healthbar.bar.BarType;

/**
 * What the health bar of one entity shows in the current frame, filled while the render state is extracted and read
 * when it is submitted (one reused instance per render state, no allocations per frame).
 */
public final class BarData {
    public boolean visible;
    public BarType type = BarType.TYPE_1;
    public float health;
    public float max;
    public float drainHealth;
    public String text = "";
    public String name;
    /** Bar anchor relative to the entity position (blocks). */
    public double x;
    public double y;
    public double z;
}
