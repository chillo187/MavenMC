package net.mavenmc.hud.network;

import java.util.List;
import net.mavenmc.hud.config.HudConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * Server → client: contents of the inspected container, equal items already combined, at most {@link #MAX_ITEMS}.
 */
public record InspectContentsPayload(BlockPos pos, List<ItemStack> items) implements CustomPacketPayload {
    /** Three rows of nine, like a single chest. */
    public static final int MAX_ITEMS = 27;

    public static final Type<InspectContentsPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(HudConfig.MOD_ID, "inspect_contents"));

    public static final StreamCodec<RegistryFriendlyByteBuf, InspectContentsPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, InspectContentsPayload::pos,
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(MAX_ITEMS)), InspectContentsPayload::items,
            InspectContentsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
