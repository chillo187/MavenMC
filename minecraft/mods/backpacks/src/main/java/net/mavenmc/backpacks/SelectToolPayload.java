package net.mavenmc.backpacks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the tool wheel chose this tool belt slot (validated by {@link ToolBelt#swap}). */
public record SelectToolPayload(int slot) implements CustomPacketPayload {
    public static final Type<SelectToolPayload> TYPE = new Type<>(TrueBackpacks.id("select_tool"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SelectToolPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(SelectToolPayload::new, SelectToolPayload::slot).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
