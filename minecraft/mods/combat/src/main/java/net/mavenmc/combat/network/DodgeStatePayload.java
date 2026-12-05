package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → client: everything the client needs to roll and to show the cooldown. Sent on join, respawn,
 * after each roll, when a charge is back and when the settings change – never every tick (the client
 * simulates the recharge in between).
 *
 * @param enabled          the dodge roll is active on this server
 * @param hungerBlocksRoll no roll at 3 or fewer drumsticks
 * @param charges          charges available now
 * @param maxCharges       charges when full
 * @param progress         ticks the current recharge has run
 * @param rechargeTicks    ticks one charge needs
 * @param distance         roll distance in blocks
 * @param staminaCost      stamina per roll before the armor penalty; 0: rolls use charges and hunger instead
 */
public record DodgeStatePayload(boolean enabled, boolean hungerBlocksRoll, int charges, int maxCharges, int progress,
                                int rechargeTicks, float distance, float staminaCost) implements CustomPacketPayload {
    public static final Type<DodgeStatePayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "dodge_state"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DodgeStatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, DodgeStatePayload::enabled,
            ByteBufCodecs.BOOL, DodgeStatePayload::hungerBlocksRoll,
            ByteBufCodecs.VAR_INT, DodgeStatePayload::charges,
            ByteBufCodecs.VAR_INT, DodgeStatePayload::maxCharges,
            ByteBufCodecs.VAR_INT, DodgeStatePayload::progress,
            ByteBufCodecs.VAR_INT, DodgeStatePayload::rechargeTicks,
            ByteBufCodecs.FLOAT, DodgeStatePayload::distance,
            ByteBufCodecs.FLOAT, DodgeStatePayload::staminaCost,
            DodgeStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
