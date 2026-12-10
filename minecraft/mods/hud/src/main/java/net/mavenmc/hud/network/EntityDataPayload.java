package net.mavenmc.hud.network;

import java.util.List;
import net.mavenmc.hud.config.HudConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;

/**
 * Server → client: data of the inspected entity that only the server knows (like Jade).
 *
 * @param effects  active effects, at most {@link #MAX_EFFECTS}
 * @param owner    name of the owner of a tamed animal, empty if none or the owner is not online
 * @param age      age of an ageable mob: below 0 ticks until grown up, above 0 breeding cooldown, 0 nothing
 * @param eggTicks ticks until a chicken lays its next egg, -1 if not a chicken
 * @param dropTicks ticks until an armadillo drops its next scute, -1 if not an armadillo
 * @param conversionTicks ticks until a zombie villager is cured, -1 if not curing
 */
public record EntityDataPayload(int entityId, List<MobEffectInstance> effects, String owner, int age, int eggTicks,
                                int dropTicks, int conversionTicks)
        implements CustomPacketPayload {
    public static final int MAX_EFFECTS = 8;

    public static final Type<EntityDataPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(HudConfig.MOD_ID, "entity_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, EntityDataPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, EntityDataPayload::entityId,
            MobEffectInstance.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_EFFECTS)), EntityDataPayload::effects,
            ByteBufCodecs.stringUtf8(64), EntityDataPayload::owner,
            ByteBufCodecs.VAR_INT, EntityDataPayload::age,
            ByteBufCodecs.VAR_INT, EntityDataPayload::eggTicks,
            ByteBufCodecs.VAR_INT, EntityDataPayload::dropTicks,
            ByteBufCodecs.VAR_INT, EntityDataPayload::conversionTicks,
            EntityDataPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
