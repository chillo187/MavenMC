package net.mavenmc.enchanting.network;

import net.mavenmc.enchanting.TrueEnchanting;
import net.mavenmc.enchanting.config.EnchantingConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server → client: the server's enchanting rules the client needs to show and predict the screens (reroll
 * cost, grindstone disenchanting and its cost).
 */
public record RulesPayload(boolean rerollEnabled, int rerollLapis, int rerollXp, boolean grindEnabled, int grindCost,
                           boolean levelChoice)
        implements CustomPacketPayload {
    public static final Type<RulesPayload> TYPE = new Type<>(TrueEnchanting.id("rules"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RulesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, RulesPayload::rerollEnabled,
            ByteBufCodecs.VAR_INT, RulesPayload::rerollLapis,
            ByteBufCodecs.VAR_INT, RulesPayload::rerollXp,
            ByteBufCodecs.BOOL, RulesPayload::grindEnabled,
            ByteBufCodecs.VAR_INT, RulesPayload::grindCost,
            ByteBufCodecs.BOOL, RulesPayload::levelChoice,
            RulesPayload::new);

    public static RulesPayload of(EnchantingConfig config) {
        return new RulesPayload(config.rerollEnabled(), config.rerollLapis(), config.rerollXp(),
                config.grindDisenchanting(), config.grindCost(), config.levelChoice());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
