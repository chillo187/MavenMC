package net.mavenmc.essentials.shulker;

import net.mavenmc.essentials.TrueEssentials;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: whether the player uses the ender chest from the inventory and so wants to see its contents. */
public record EnderChestWishPayload(boolean wanted) implements CustomPacketPayload {
    public static final Type<EnderChestWishPayload> TYPE = new Type<>(TrueEssentials.id("ender_chest_wish"));
    public static final StreamCodec<RegistryFriendlyByteBuf, EnderChestWishPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, EnderChestWishPayload::wanted, EnderChestWishPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
