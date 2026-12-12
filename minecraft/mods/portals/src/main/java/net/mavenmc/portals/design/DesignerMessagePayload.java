package net.mavenmc.portals.design;

import net.mavenmc.portals.TruePortals;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: why "Build directly" did not work (translation key), shown in the open designer (TP8f). */
public record DesignerMessagePayload(String message) implements CustomPacketPayload {
    public static final Type<DesignerMessagePayload> TYPE = new Type<>(TruePortals.id("designer_message"));
    public static final StreamCodec<FriendlyByteBuf, DesignerMessagePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(256), DesignerMessagePayload::message, DesignerMessagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
