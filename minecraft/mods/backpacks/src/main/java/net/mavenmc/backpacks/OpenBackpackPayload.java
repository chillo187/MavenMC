package net.mavenmc.backpacks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: the player pressed the backpack key (B) to open the worn backpack. */
public record OpenBackpackPayload() implements CustomPacketPayload {
    public static final OpenBackpackPayload INSTANCE = new OpenBackpackPayload();
    public static final Type<OpenBackpackPayload> TYPE = new Type<>(TrueBackpacks.id("open_backpack"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenBackpackPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
