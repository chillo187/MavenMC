package net.mavenmc.essentials.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;

/**
 * Stackable potions and stews (package E6). On a server its own file counts, in singleplayer this one.
 *
 * @param potionStackSize   most potions (also splash, lingering and water bottles) in one slot
 * @param stewStackSize     most stews and soups in one slot
 * @param throwCooldown     ticks before the next splash or lingering potion can be thrown (0 = none)
 */
public record StackSettings(int potionStackSize, int stewStackSize, int throwCooldown) {
    public static final int MAX_STACK = 64;
    public static final int MAX_COOLDOWN = 100;
    public static final StackSettings DEFAULTS = new StackSettings(16, 16, 20);

    static final MapCodec<StackSettings> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.intRange(1, MAX_STACK), "potionStackSize", DEFAULTS.potionStackSize).forGetter(StackSettings::potionStackSize),
            ConfigField.of(Codec.intRange(1, MAX_STACK), "stewStackSize", DEFAULTS.stewStackSize).forGetter(StackSettings::stewStackSize),
            ConfigField.of(Codec.intRange(0, MAX_COOLDOWN), "throwCooldown", DEFAULTS.throwCooldown).forGetter(StackSettings::throwCooldown)
    ).apply(instance, StackSettings::new));

    public StackSettings withPotionStackSize(int value) {
        return new StackSettings(value, stewStackSize, throwCooldown);
    }

    public StackSettings withStewStackSize(int value) {
        return new StackSettings(potionStackSize, value, throwCooldown);
    }

    public StackSettings withThrowCooldown(int value) {
        return new StackSettings(potionStackSize, stewStackSize, value);
    }
}
