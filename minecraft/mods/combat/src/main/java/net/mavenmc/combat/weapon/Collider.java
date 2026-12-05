package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.phys.Vec3;

/**
 * Hit box of an attack (Epic Fight's {@code MultiOBBCollider}): an oriented box in the space of a skeleton joint
 * (usually the weapon joint), swept along the swing.
 *
 * @param count  boxes per sweep at normal speed (Epic Fight: more boxes for faster swings)
 * @param size   half the box size in blocks (joint space)
 * @param center box centre in blocks (joint space; -z points along the blade)
 */
public record Collider(int count, Vec3 size, Vec3 center) {
    /** Epic Fight's sword collider (default for weapon types without their own). */
    public static final Collider SWORD = new Collider(3, new Vec3(0.4, 0.4, 0.7), new Vec3(0.0, 0.0, -0.35));

    public static final Codec<Collider> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, 16).optionalFieldOf("count", 3).forGetter(Collider::count),
            Vec3.CODEC.fieldOf("size").forGetter(Collider::size),
            Vec3.CODEC.optionalFieldOf("center", Vec3.ZERO).forGetter(Collider::center)
    ).apply(instance, Collider::new));
}
