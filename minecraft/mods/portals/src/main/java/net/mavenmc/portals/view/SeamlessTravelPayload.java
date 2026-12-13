package net.mavenmc.portals.view;

import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: the player just walked into the portal at {@code cell} from the side its surface faces
 * ({@code positiveSide}) or from the other one, and has already moved himself to the other end. The server checks it
 * and moves its player the same way.
 */
public record SeamlessTravelPayload(BlockPos cell, boolean positiveSide) implements CustomPacketPayload {
    public static final Type<SeamlessTravelPayload> TYPE = new Type<>(TruePortals.id("seamless_travel"));
    public static final StreamCodec<FriendlyByteBuf, SeamlessTravelPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SeamlessTravelPayload::cell,
            ByteBufCodecs.BOOL, SeamlessTravelPayload::positiveSide,
            SeamlessTravelPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
