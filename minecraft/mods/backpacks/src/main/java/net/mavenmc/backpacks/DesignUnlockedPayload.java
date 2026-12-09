package net.mavenmc.backpacks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: the player has just unlocked a design; the client shows an advancement-style toast. */
public record DesignUnlockedPayload(int design) implements CustomPacketPayload {
    public static final Type<DesignUnlockedPayload> TYPE = new Type<>(TrueBackpacks.id("design_unlocked"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DesignUnlockedPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DesignUnlockedPayload::design, DesignUnlockedPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
