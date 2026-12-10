package net.mavenmc.hud.network;

import net.mavenmc.hud.config.HudConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client → server: the Inspector looks at this block and asks for its contents (like Jade's RequestBlockPacket).
 * The server checks rate, range and that the chunk is loaded before it answers.
 */
public record InspectBlockPayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<InspectBlockPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(HudConfig.MOD_ID, "inspect_block"));

    public static final StreamCodec<RegistryFriendlyByteBuf, InspectBlockPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, InspectBlockPayload::pos,
            InspectBlockPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
