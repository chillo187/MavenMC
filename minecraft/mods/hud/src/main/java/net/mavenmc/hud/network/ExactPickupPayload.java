package net.mavenmc.hud.network;

import net.mavenmc.hud.config.HudConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → client: the player picked up {@code amount} items from this item entity, but only part of the stack
 * fitted into the inventory – the game sends no pick-up packet in that case.
 */
public record ExactPickupPayload(int itemEntityId, int amount) implements CustomPacketPayload {
    public static final Type<ExactPickupPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(HudConfig.MOD_ID, "exact_pickup"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ExactPickupPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ExactPickupPayload::itemEntityId,
            ByteBufCodecs.VAR_INT, ExactPickupPayload::amount,
            ExactPickupPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
