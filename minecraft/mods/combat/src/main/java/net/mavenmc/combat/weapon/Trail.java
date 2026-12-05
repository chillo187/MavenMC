package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/**
 * The weapon trail of a weapon type (Epic Fight's item skin {@code trail}): a light streak between two points along
 * the blade, drawn while an attack animation asks for it. Points are in the weapon joint's frame (blocks; the blade
 * points along −z), like the hit box centre.
 *
 * @param begin          point near the grip
 * @param end            point near the tip
 * @param color          colour as red, green, blue (0–255)
 * @param lifetime       ticks a trail piece stays visible
 * @param interpolations trail pieces per tick
 */
public record Trail(Vec3 begin, Vec3 end, List<Integer> color, int lifetime, int interpolations) {
    public static final Codec<Trail> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Vec3.CODEC.fieldOf("begin").forGetter(Trail::begin),
            Vec3.CODEC.fieldOf("end").forGetter(Trail::end),
            Codec.intRange(0, 255).listOf(3, 3).optionalFieldOf("color", List.of(216, 216, 216)).forGetter(Trail::color),
            Codec.intRange(1, 20).optionalFieldOf("lifetime", 4).forGetter(Trail::lifetime),
            Codec.intRange(1, 12).optionalFieldOf("interpolations", 4).forGetter(Trail::interpolations)
    ).apply(instance, Trail::new));
}
