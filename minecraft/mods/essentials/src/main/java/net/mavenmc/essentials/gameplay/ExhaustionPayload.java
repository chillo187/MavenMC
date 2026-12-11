package net.mavenmc.essentials.gameplay;

import net.mavenmc.essentials.TrueEssentials;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: the player's exhaustion (0 to 4), which vanilla does not send (package G1). */
public record ExhaustionPayload(float exhaustion) implements CustomPacketPayload {
    public static final Type<ExhaustionPayload> TYPE = new Type<>(TrueEssentials.id("exhaustion"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ExhaustionPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, ExhaustionPayload::exhaustion, ExhaustionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
