package net.mavenmc.essentials.gameplay;

import net.mavenmc.essentials.TrueEssentials;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client values of the food values (package G1, as AppleSkin's sync payloads). */
public final class FoodSyncPayloads {
    private FoodSyncPayloads() {
    }

    /** The player's exhaustion (0 to 4), which vanilla never sends. */
    public record Exhaustion(float exhaustion) implements CustomPacketPayload {
        public static final Type<Exhaustion> TYPE = new Type<>(TrueEssentials.id("exhaustion"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Exhaustion> CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, Exhaustion::exhaustion, Exhaustion::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The player's saturation; vanilla sends it only when it reaches 0. */
    public record Saturation(float saturation) implements CustomPacketPayload {
        public static final Type<Saturation> TYPE = new Type<>(TrueEssentials.id("saturation"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Saturation> CODEC = StreamCodec.composite(
                ByteBufCodecs.FLOAT, Saturation::saturation, Saturation::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** The game rule for natural health regeneration (estimated health of held food). */
    public record NaturalRegeneration(boolean enabled) implements CustomPacketPayload {
        public static final Type<NaturalRegeneration> TYPE = new Type<>(TrueEssentials.id("natural_regeneration"));
        public static final StreamCodec<RegistryFriendlyByteBuf, NaturalRegeneration> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, NaturalRegeneration::enabled, NaturalRegeneration::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
