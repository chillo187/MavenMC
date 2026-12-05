package net.mavenmc.combat.weapon;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/**
 * Item component {@code true_combat:weapon}: the weapon type of an item. This is the contract for True Weapons and
 * other mods: give an item this component (or put it in the tag {@code #<ns>:weapon_type/<name>}) and True Combat
 * supplies combos, hits and animations. Example: {@code "true_combat:weapon": {"type": "true_combat:katana"}}.
 */
public record WeaponComponent(Identifier type) {
    public static final Codec<WeaponComponent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Identifier.CODEC.fieldOf("type").forGetter(WeaponComponent::type)
    ).apply(instance, WeaponComponent::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, WeaponComponent> STREAM_CODEC =
            Identifier.STREAM_CODEC.<RegistryFriendlyByteBuf>cast().map(WeaponComponent::new, WeaponComponent::type);
}
