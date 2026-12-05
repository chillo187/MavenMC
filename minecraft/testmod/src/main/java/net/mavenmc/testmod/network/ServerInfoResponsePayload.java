package net.mavenmc.testmod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.mavenmc.testmod.TestMod;

/**
 * Server → client: answer to {@link ServerInfoRequestPayload}.
 *
 * @param requestId     id from the request
 * @param playersOnline number of players currently online
 */
public record ServerInfoResponsePayload(int requestId, int playersOnline) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ServerInfoResponsePayload> TYPE =
            new CustomPacketPayload.Type<>(TestMod.id("server_info_response"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerInfoResponsePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ServerInfoResponsePayload::requestId,
            ByteBufCodecs.VAR_INT, ServerInfoResponsePayload::playersOnline,
            ServerInfoResponsePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
