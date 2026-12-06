package net.mavenmc.weapons.hitmarker;

import net.mavenmc.weapons.TrueWeapons;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: the player's projectile hit a living entity ({@code kill} = it died from the hit). */
public record HitMarkerPayload(boolean kill) implements CustomPacketPayload {
    public static final Type<HitMarkerPayload> TYPE = new Type<>(TrueWeapons.id("hitmarker"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HitMarkerPayload> CODEC =
            StreamCodec.composite(ByteBufCodecs.BOOL, HitMarkerPayload::kill, HitMarkerPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
