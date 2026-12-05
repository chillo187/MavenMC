package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Both directions: a player's combat mode. Client → server when the player switches (entity id ignored); server →
 * clients so others see the weapon drawn or sheathed.
 *
 * @param combat {@code true}: combat mode (weapon drawn); {@code false}: travel mode (weapon sheathed, vanilla rules)
 */
public record CombatModePayload(int entityId, boolean combat) implements CustomPacketPayload {
    public static final Type<CombatModePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "combat_mode"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CombatModePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CombatModePayload::entityId,
            ByteBufCodecs.BOOL, CombatModePayload::combat,
            CombatModePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
