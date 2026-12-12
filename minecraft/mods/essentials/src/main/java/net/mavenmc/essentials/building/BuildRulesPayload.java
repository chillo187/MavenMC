package net.mavenmc.essentials.building;

import net.mavenmc.essentials.TrueEssentials;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → client: the building rules of this server (packages B2 and B3). */
public record BuildRulesPayload(boolean freeLadders, boolean climbableChains, boolean extendDownward, boolean connectFences,
                                boolean armorLimit40, boolean armorStandMenu) implements CustomPacketPayload {
    public static final Type<BuildRulesPayload> TYPE = new Type<>(TrueEssentials.id("build_rules"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BuildRulesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, BuildRulesPayload::freeLadders,
            ByteBufCodecs.BOOL, BuildRulesPayload::climbableChains,
            ByteBufCodecs.BOOL, BuildRulesPayload::extendDownward,
            ByteBufCodecs.BOOL, BuildRulesPayload::connectFences,
            ByteBufCodecs.BOOL, BuildRulesPayload::armorLimit40,
            ByteBufCodecs.BOOL, BuildRulesPayload::armorStandMenu,
            BuildRulesPayload::new);

    public BuildRules.Rules rules() {
        return new BuildRules.Rules(freeLadders, climbableChains, extendDownward, connectFences, armorLimit40, armorStandMenu);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
