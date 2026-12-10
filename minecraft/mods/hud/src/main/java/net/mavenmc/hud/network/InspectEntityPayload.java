package net.mavenmc.hud.network;

import net.mavenmc.hud.config.HudConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: the Inspector looks at this entity and asks for its server data (like Jade's RequestEntityPacket). */
public record InspectEntityPayload(int entityId) implements CustomPacketPayload {
    public static final Type<InspectEntityPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(HudConfig.MOD_ID, "inspect_entity"));

    public static final StreamCodec<RegistryFriendlyByteBuf, InspectEntityPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, InspectEntityPayload::entityId,
            InspectEntityPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
