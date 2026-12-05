package net.mavenmc.combat.network;

import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server → clients: what a player's guard does, for its animations (and for the guarding player itself: blocked hits
 * and guard breaks).
 *
 * @param event     what happened
 * @param animation the animation to show (guard pose, hit reaction or guard break)
 * @param ticks     guard break: how long the player is stunned
 */
public record GuardStatePayload(int entityId, Event event, Identifier animation, int ticks) implements CustomPacketPayload {
    public enum Event {
        /** The guard is up (animation: the guard pose). */
        RAISED,
        /** The guard is down. */
        LOWERED,
        /** A hit was blocked (animation: the reaction). */
        BLOCKED,
        /** Not enough stamina: the guard broke (animation: the stagger; the player is stunned for {@code ticks}). */
        BROKEN
    }

    public static final Type<GuardStatePayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "guard_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, GuardStatePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, GuardStatePayload::entityId,
            ByteBufCodecs.VAR_INT.map(i -> Event.values()[Math.clamp(i, 0, Event.values().length - 1)], Event::ordinal),
            GuardStatePayload::event,
            Identifier.STREAM_CODEC, GuardStatePayload::animation,
            ByteBufCodecs.VAR_INT, GuardStatePayload::ticks,
            GuardStatePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
