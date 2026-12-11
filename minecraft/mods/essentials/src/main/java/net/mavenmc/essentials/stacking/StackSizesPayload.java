package net.mavenmc.essentials.stacking;

import net.mavenmc.essentials.TrueEssentials;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: the stack sizes and the throw cooldown of this server (package E6). */
public record StackSizesPayload(int potions, int stews, int throwCooldown) implements CustomPacketPayload {
    public static final Type<StackSizesPayload> TYPE = new Type<>(TrueEssentials.id("stack_sizes"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StackSizesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StackSizesPayload::potions,
            ByteBufCodecs.VAR_INT, StackSizesPayload::stews,
            ByteBufCodecs.VAR_INT, StackSizesPayload::throwCooldown,
            StackSizesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
