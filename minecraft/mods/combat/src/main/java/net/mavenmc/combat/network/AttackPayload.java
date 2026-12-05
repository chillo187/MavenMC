package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: the player tapped attack with a weapon (the server decides which combo attack starts). */
public record AttackPayload() implements CustomPacketPayload {
    public static final AttackPayload INSTANCE = new AttackPayload();
    public static final Type<AttackPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "attack"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AttackPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
