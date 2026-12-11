package net.mavenmc.portals.editor;

import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: the editor sets the frequency code (0–9999) of the portal at {@code pos}, or removes it ({@code code}
 * -1) (TP8b). Checked like a colour change.
 */
public record SetFrequencyPayload(BlockPos pos, int code) implements CustomPacketPayload {
    public static final Type<SetFrequencyPayload> TYPE = new Type<>(TruePortals.id("set_frequency"));
    public static final StreamCodec<FriendlyByteBuf, SetFrequencyPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetFrequencyPayload::pos,
            ByteBufCodecs.VAR_INT, SetFrequencyPayload::code,
            SetFrequencyPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
