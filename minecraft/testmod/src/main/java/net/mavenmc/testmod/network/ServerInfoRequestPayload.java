package net.mavenmc.testmod.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.mavenmc.testmod.TestMod;

/**
 * Client → server: asks the server for basic information.
 *
 * @param requestId client-chosen id (must be &gt;= 0), echoed in the response
 */
public record ServerInfoRequestPayload(int requestId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ServerInfoRequestPayload> TYPE =
            new CustomPacketPayload.Type<>(TestMod.id("server_info_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ServerInfoRequestPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ServerInfoRequestPayload::requestId,
            ServerInfoRequestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
