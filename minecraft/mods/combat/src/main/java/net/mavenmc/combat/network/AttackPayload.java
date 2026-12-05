package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.weapon.Moveset;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client → server: the player tapped attack with a weapon. The client tells which kind of attack its movement asks
 * for (sprinting: dash, jumping: air attack); the server checks it and decides which attack starts.
 */
public record AttackPayload(Moveset.Kind kind) implements CustomPacketPayload {
    public static final Type<AttackPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "attack"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AttackPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, payload -> payload.kind().ordinal(),
            ordinal -> new AttackPayload(Moveset.Kind.values()[Math.clamp(ordinal, 0, Moveset.Kind.values().length - 1)]));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
