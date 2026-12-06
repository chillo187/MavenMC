package net.mavenmc.weapons.dummy;

import net.mavenmc.weapons.TrueWeapons;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: a training dummy took {@code amount} damage (for the damage numbers and DPS display). */
public record DummyHitPayload(int entityId, float amount) implements CustomPacketPayload {
    public static final Type<DummyHitPayload> TYPE = new Type<>(TrueWeapons.id("dummy_hit"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DummyHitPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DummyHitPayload::entityId, ByteBufCodecs.FLOAT, DummyHitPayload::amount,
            DummyHitPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
