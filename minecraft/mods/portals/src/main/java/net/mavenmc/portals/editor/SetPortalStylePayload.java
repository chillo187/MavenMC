package net.mavenmc.portals.editor;

import net.mavenmc.portals.TruePortals;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: the editor picked surface and particles for the portal at {@code pos} (owner request 2026-12-12). The server checks the Portal Stick,
 * the reach and the block before it changes anything.
 */
public record SetPortalStylePayload(BlockPos pos, int surface, int particle, int particleColor) implements CustomPacketPayload {
    public static final Type<SetPortalStylePayload> TYPE = new Type<>(TruePortals.id("set_portal_style"));
    public static final StreamCodec<FriendlyByteBuf, SetPortalStylePayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetPortalStylePayload::pos,
            ByteBufCodecs.VAR_INT, SetPortalStylePayload::surface,
            ByteBufCodecs.VAR_INT, SetPortalStylePayload::particle,
            ByteBufCodecs.INT, SetPortalStylePayload::particleColor,
            SetPortalStylePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
