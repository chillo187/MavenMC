package net.mavenmc.enchanting.network;

import net.mavenmc.enchanting.TrueEnchanting;
import net.mavenmc.enchanting.config.EnchantingConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: whether rerolling works on this server and what it costs (for the book tooltip). */
public record RerollRulesPayload(boolean enabled, int lapis, int xp) implements CustomPacketPayload {
    public static final Type<RerollRulesPayload> TYPE = new Type<>(TrueEnchanting.id("reroll_rules"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RerollRulesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, RerollRulesPayload::enabled,
            ByteBufCodecs.VAR_INT, RerollRulesPayload::lapis,
            ByteBufCodecs.VAR_INT, RerollRulesPayload::xp,
            RerollRulesPayload::new);

    public static RerollRulesPayload of(EnchantingConfig config) {
        return new RerollRulesPayload(config.rerollEnabled(), config.rerollLapis(), config.rerollXp());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
