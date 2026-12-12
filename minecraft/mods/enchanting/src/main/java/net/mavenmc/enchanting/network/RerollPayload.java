package net.mavenmc.enchanting.network;

import net.mavenmc.enchanting.TrueEnchanting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: the player clicked the book in the open enchanting table to reroll the offers. */
public record RerollPayload() implements CustomPacketPayload {
    public static final RerollPayload INSTANCE = new RerollPayload();
    public static final Type<RerollPayload> TYPE = new Type<>(TrueEnchanting.id("reroll"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RerollPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
