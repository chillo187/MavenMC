package net.mavenmc.essentials.shulker;

import java.util.List;
import net.mavenmc.essentials.TrueEssentials;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** Server → client: the contents of the player's ender chest (the client does not know them otherwise). */
public record EnderChestPayload(List<ItemStack> items) implements CustomPacketPayload {
    public static final Type<EnderChestPayload> TYPE = new Type<>(TrueEssentials.id("ender_chest"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EnderChestPayload> CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(BoxContents.SIZE)), EnderChestPayload::items,
            EnderChestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
