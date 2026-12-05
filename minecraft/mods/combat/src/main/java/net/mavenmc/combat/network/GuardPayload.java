package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Client → server: the player raised or lowered the guard (use key held with a weapon that can guard). */
public record GuardPayload(boolean guarding) implements CustomPacketPayload {
    public static final Type<GuardPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "guard"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GuardPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, GuardPayload::guarding, GuardPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
