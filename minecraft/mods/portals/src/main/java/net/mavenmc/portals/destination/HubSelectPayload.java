package net.mavenmc.portals.destination;

import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: the player picked target {@code index} of the hub at {@code hub} (TP6a); the server checks it. */
public record HubSelectPayload(BlockPos hub, int index) implements CustomPacketPayload {
    public static final Type<HubSelectPayload> TYPE = new Type<>(TruePortals.id("hub_select"));
    public static final StreamCodec<FriendlyByteBuf, HubSelectPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, HubSelectPayload::hub, ByteBufCodecs.VAR_INT, HubSelectPayload::index, HubSelectPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
