package net.mavenmc.backpacks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: the quiver wheel chose this quiver slot (validated by {@link Quiver#select}). */
public record SelectQuiverSlotPayload(int slot) implements CustomPacketPayload {
    public static final Type<SelectQuiverSlotPayload> TYPE = new Type<>(TrueBackpacks.id("select_quiver_slot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SelectQuiverSlotPayload> CODEC =
            ByteBufCodecs.VAR_INT.map(SelectQuiverSlotPayload::new, SelectQuiverSlotPayload::slot).cast();

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
