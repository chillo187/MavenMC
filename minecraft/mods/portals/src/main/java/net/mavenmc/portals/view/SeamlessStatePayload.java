package net.mavenmc.portals.view;

import net.mavenmc.portals.TruePortals;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: whether this player sees through portals (and so walks through them without a break), and how far
 * his game holds the world. While on, the server leaves travelling through such portals to {@link SeamlessTravelPayload}.
 */
public record SeamlessStatePayload(boolean on, int renderDistance) implements CustomPacketPayload {
    public static final Type<SeamlessStatePayload> TYPE = new Type<>(TruePortals.id("seamless_state"));
    public static final StreamCodec<FriendlyByteBuf, SeamlessStatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, SeamlessStatePayload::on,
            ByteBufCodecs.VAR_INT, SeamlessStatePayload::renderDistance,
            SeamlessStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
