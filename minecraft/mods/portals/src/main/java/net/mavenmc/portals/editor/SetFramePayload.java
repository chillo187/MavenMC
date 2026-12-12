package net.mavenmc.portals.editor;

import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: the editor gives the portal at {@code pos} another frame block (TP8d, creative mode only). The server
 * checks the stick, reach, creative mode and the block.
 */
public record SetFramePayload(BlockPos pos, String block) implements CustomPacketPayload {
    public static final Type<SetFramePayload> TYPE = new Type<>(TruePortals.id("set_frame"));
    public static final StreamCodec<FriendlyByteBuf, SetFramePayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetFramePayload::pos,
            ByteBufCodecs.stringUtf8(256), SetFramePayload::block,
            SetFramePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
