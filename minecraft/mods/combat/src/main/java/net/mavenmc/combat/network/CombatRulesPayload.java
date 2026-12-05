package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → client: which combat features the server runs (sent on join and when the settings change). */
public record CombatRulesPayload(boolean weaponMovesets, boolean weaponTypesByName, boolean guard) implements CustomPacketPayload {
    public static final Type<CombatRulesPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "rules"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CombatRulesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, CombatRulesPayload::weaponMovesets,
            ByteBufCodecs.BOOL, CombatRulesPayload::weaponTypesByName,
            ByteBufCodecs.BOOL, CombatRulesPayload::guard,
            CombatRulesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
