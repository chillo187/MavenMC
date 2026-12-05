package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Client → server: the player pressed the roll key and started rolling in the given world direction
 * (unit vector). The server validates it before charging the roll (cooldown, conditions, direction).
 */
public record RollRequestPayload(float directionX, float directionZ) implements CustomPacketPayload {
    public static final Type<RollRequestPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "roll"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RollRequestPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, RollRequestPayload::directionX,
            ByteBufCodecs.FLOAT, RollRequestPayload::directionZ,
            RollRequestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
