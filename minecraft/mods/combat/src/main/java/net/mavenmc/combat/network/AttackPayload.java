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
 * for (sprinting: dash, jumping: air attack) and which entity it aims at (the attack's step stops in front of it; -1:
 * none); the server checks both and decides which attack starts. It also sends where it stood when it tapped
 * ({@code x}, {@code y}, {@code z}, {@code yaw}): the server's view of a running player lags behind, and the attack's hit boxes
 * start from there (the server accepts it only near its own view).
 */
public record AttackPayload(Moveset.Kind kind, int target, double x, double y, double z, float yaw) implements CustomPacketPayload {
    public static final Type<AttackPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "attack"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AttackPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, payload -> payload.kind().ordinal(),
            ByteBufCodecs.VAR_INT, payload -> payload.target() + 1,
            ByteBufCodecs.DOUBLE, AttackPayload::x,
            ByteBufCodecs.DOUBLE, AttackPayload::y,
            ByteBufCodecs.DOUBLE, AttackPayload::z,
            ByteBufCodecs.FLOAT, AttackPayload::yaw,
            (ordinal, target, x, y, z, yaw) -> new AttackPayload(
                    Moveset.Kind.values()[Math.clamp(ordinal, 0, Moveset.Kind.values().length - 1)], target - 1, x, y, z, yaw));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
