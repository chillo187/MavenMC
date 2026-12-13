package net.mavenmc.enchanting.network;

import net.mavenmc.enchanting.TrueEnchanting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: how many bookshelves count, set with the slider in the open enchanting table. */
public record LevelPayload(int shelves) implements CustomPacketPayload {
    public static final Type<LevelPayload> TYPE = new Type<>(TrueEnchanting.id("level"));
    public static final StreamCodec<RegistryFriendlyByteBuf, LevelPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, LevelPayload::shelves, LevelPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
