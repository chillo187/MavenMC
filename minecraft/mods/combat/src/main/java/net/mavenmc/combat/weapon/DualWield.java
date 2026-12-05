package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;

/**
 * Attacks while both hands hold a weapon of the same type (Epic Fight's dual wielding of swords and daggers).
 *
 * @param maxTargets targets per hit window (default: the weapon type's)
 */
public record DualWield(List<WeaponAttack> combo, Optional<WeaponAttack> dash, Optional<WeaponAttack> air,
                        Optional<Stance> stance, Optional<Integer> maxTargets, Optional<Guard> guard) {
    public static final Codec<DualWield> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            WeaponAttack.CODEC.listOf(1, 8).fieldOf("combo").forGetter(DualWield::combo),
            WeaponAttack.CODEC.optionalFieldOf("dash").forGetter(DualWield::dash),
            WeaponAttack.CODEC.optionalFieldOf("air").forGetter(DualWield::air),
            Stance.CODEC.optionalFieldOf("stance").forGetter(DualWield::stance),
            Codec.intRange(1, 16).optionalFieldOf("max_targets").forGetter(DualWield::maxTargets),
            Guard.CODEC.optionalFieldOf("guard").forGetter(DualWield::guard)
    ).apply(instance, DualWield::new));
}
