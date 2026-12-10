package net.mavenmc.backpacks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * Client to server, for other mods without a code dependency (True Essentials' auto refill, request 2026-12-10):
 * "put one stack of this item from the worn backpack into this hand slot". Payload id
 * {@code true_backpacks:refill_from_backpack}; fields in order: {@code slot} as VarInt (0–8 hotbar, 40 off hand) and
 * {@code template} as {@link ItemStack#STREAM_CODEC} (item and components must match, the count is ignored).
 * The server checks everything ({@link BackpackRefill#refill}); senders should check {@code ClientPlayNetworking.canSend}.
 */
public record RefillFromBackpackPayload(int slot, ItemStack template) implements CustomPacketPayload {
    public static final Type<RefillFromBackpackPayload> TYPE = new Type<>(TrueBackpacks.id("refill_from_backpack"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RefillFromBackpackPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RefillFromBackpackPayload::slot,
            ItemStack.STREAM_CODEC, RefillFromBackpackPayload::template,
            RefillFromBackpackPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
