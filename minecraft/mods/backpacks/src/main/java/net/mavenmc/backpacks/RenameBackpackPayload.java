package net.mavenmc.backpacks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: rename the open backpack (pencil in the backpack screen). The server filters and trims it. */
public record RenameBackpackPayload(String name) implements CustomPacketPayload {
    public static final Type<RenameBackpackPayload> TYPE = new Type<>(TrueBackpacks.id("rename_backpack"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RenameBackpackPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(BackpackMenu.MAX_NAME_LENGTH * 4), RenameBackpackPayload::name, RenameBackpackPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
