package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → client: the player's stamina (sent when it changes).
 *
 * @param used       the server uses stamina (guard or rolls that cost stamina)
 * @param max        the player's wheel (base plus bonus, at most a full wheel)
 * @param costFactor how much the armor raises stamina costs (the client checks rolls with it)
 * @param exhausted  the wheel ran empty and is not yet a quarter full again
 */
public record StaminaPayload(boolean used, float stamina, float max, float costFactor, boolean exhausted) implements CustomPacketPayload {
    public static final Type<StaminaPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "stamina"));
    public static final StreamCodec<RegistryFriendlyByteBuf, StaminaPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, StaminaPayload::used,
            ByteBufCodecs.FLOAT, StaminaPayload::stamina,
            ByteBufCodecs.FLOAT, StaminaPayload::max,
            ByteBufCodecs.FLOAT, StaminaPayload::costFactor,
            ByteBufCodecs.BOOL, StaminaPayload::exhausted,
            StaminaPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
