package net.mavenmc.portals.editor;

import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: the editor picked a colour for the portal at {@code pos} (TP8a). The server checks the Portal Stick,
 * the reach and the block before it recolours anything.
 */
public record SetPortalColorPayload(BlockPos pos, int color) implements CustomPacketPayload {
    public static final Type<SetPortalColorPayload> TYPE = new Type<>(TruePortals.id("set_portal_color"));
    public static final StreamCodec<FriendlyByteBuf, SetPortalColorPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetPortalColorPayload::pos,
            ByteBufCodecs.VAR_INT, SetPortalColorPayload::color,
            SetPortalColorPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
