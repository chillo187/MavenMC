package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: the player pressed the sheathe/draw key. */
public record SheathPayload() implements CustomPacketPayload {
    public static final SheathPayload INSTANCE = new SheathPayload();
    public static final Type<SheathPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "sheath"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SheathPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
