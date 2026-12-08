package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → client: everything the client needs to roll. Sent on join, respawn, after each roll, when the armor or the
 * settings change – never every tick.
 *
 * @param enabled  the dodge roll is active on this server
 * @param distance roll distance in blocks
 * @param cost     stamina per roll
 */
public record DodgeStatePayload(boolean enabled, float distance, float cost) implements CustomPacketPayload {
    public static final Type<DodgeStatePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "dodge_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DodgeStatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, DodgeStatePayload::enabled,
            ByteBufCodecs.FLOAT, DodgeStatePayload::distance,
            ByteBufCodecs.FLOAT, DodgeStatePayload::cost,
            DodgeStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
