package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import net.mavenmc.core.config.ConfigField;

/** Shape of the area an attack hits, in front of the attacker. Exact swept boxes follow in phase C2. */
public enum HitShape {
    /** Wide sideways slash: targets within the angle left and right of the view direction. */
    HORIZONTAL,
    /** Overhead or upward strike: narrow sideways, the full angle up and down. */
    VERTICAL,
    /** Stab: a narrow cone straight ahead. */
    THRUST;

    public static final Codec<HitShape> CODEC = ConfigField.enumCodec(HitShape.class);
}
