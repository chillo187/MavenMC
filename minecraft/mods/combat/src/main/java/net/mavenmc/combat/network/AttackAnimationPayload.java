package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → nearby clients: a player started an attack animation. The attacker's own client starts it locally. */
public record AttackAnimationPayload(int entityId, Identifier animation, int fadeTicks, float speed) implements CustomPacketPayload {
    public static final Type<AttackAnimationPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "attack_animation"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AttackAnimationPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AttackAnimationPayload::entityId,
            Identifier.STREAM_CODEC, AttackAnimationPayload::animation,
            ByteBufCodecs.VAR_INT, AttackAnimationPayload::fadeTicks,
            ByteBufCodecs.FLOAT, AttackAnimationPayload::speed,
            AttackAnimationPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
