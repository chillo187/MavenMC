package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → nearby clients: a player started a roll (entity id and world direction), so their clients play the roll
 * animation. The rolling player's own client starts it locally without waiting.
 */
public record RollAnimationPayload(int entityId, float directionX, float directionZ) implements CustomPacketPayload {
    public static final Type<RollAnimationPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "roll_animation"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RollAnimationPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, RollAnimationPayload::entityId,
            ByteBufCodecs.FLOAT, RollAnimationPayload::directionX,
            ByteBufCodecs.FLOAT, RollAnimationPayload::directionZ,
            RollAnimationPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
