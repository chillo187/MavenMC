package net.mavenmc.portals.design;

import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: the player right-clicked a blueprint block at {@code pos} with a block in hand {@code hand}
 * (0 = main hand, 1 = off hand; owner feedback 2026-12-12). The server checks reach, the blueprint and the item.
 */
public record PlaceGhostBlockPayload(BlockPos pos, int hand) implements CustomPacketPayload {
    public static final Type<PlaceGhostBlockPayload> TYPE = new Type<>(TruePortals.id("place_ghost_block"));
    public static final StreamCodec<FriendlyByteBuf, PlaceGhostBlockPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, PlaceGhostBlockPayload::pos,
            ByteBufCodecs.VAR_INT, PlaceGhostBlockPayload::hand,
            PlaceGhostBlockPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
