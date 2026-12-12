package net.mavenmc.portals.design;

import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: open the designer for a new portal at the Portal Control Block {@code pos} (TP8f). */
public record OpenDesignerPayload(BlockPos pos, Direction facing) implements CustomPacketPayload {
    public static final Type<OpenDesignerPayload> TYPE = new Type<>(TruePortals.id("open_designer"));
    public static final StreamCodec<FriendlyByteBuf, OpenDesignerPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, OpenDesignerPayload::pos,
            ByteBufCodecs.VAR_INT.map(Direction::from2DDataValue, Direction::get2DDataValue), OpenDesignerPayload::facing,
            OpenDesignerPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
