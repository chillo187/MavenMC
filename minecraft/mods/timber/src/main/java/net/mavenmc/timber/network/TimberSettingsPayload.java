package net.mavenmc.timber.network;

import net.mavenmc.timber.config.TimberConfig;
import net.mavenmc.timber.fell.ChopSpeed;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server → client: the felling rules the client needs to show the right chopping speed. */
public record TimberSettingsPayload(int mode, int sneakMode, boolean requireAxe, boolean slowBigTrees, int maxLogs,
                                    boolean disabled) implements CustomPacketPayload {
    public static final Type<TimberSettingsPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath("true_timber", "settings"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TimberSettingsPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TimberSettingsPayload::mode,
            ByteBufCodecs.VAR_INT, TimberSettingsPayload::sneakMode,
            ByteBufCodecs.BOOL, TimberSettingsPayload::requireAxe,
            ByteBufCodecs.BOOL, TimberSettingsPayload::slowBigTrees,
            ByteBufCodecs.VAR_INT, TimberSettingsPayload::maxLogs,
            ByteBufCodecs.BOOL, TimberSettingsPayload::disabled,
            TimberSettingsPayload::new);

    public static TimberSettingsPayload of(ChopSpeed.Rules rules) {
        return new TimberSettingsPayload(rules.mode().ordinal(), rules.sneakMode().ordinal(), rules.requireAxe(),
                rules.slowBigTrees(), rules.maxLogs(), rules.disabledForPlayer());
    }

    /** Converts back; out-of-range values (newer server) fall back to defaults. */
    public ChopSpeed.Rules toRules() {
        TimberConfig.FellingMode[] modes = TimberConfig.FellingMode.values();
        TimberConfig.SneakMode[] sneakModes = TimberConfig.SneakMode.values();
        return new ChopSpeed.Rules(
                mode >= 0 && mode < modes.length ? modes[mode] : TimberConfig.DEFAULTS.fellingMode(),
                sneakMode >= 0 && sneakMode < sneakModes.length ? sneakModes[sneakMode] : TimberConfig.DEFAULTS.sneakMode(),
                requireAxe, slowBigTrees, Math.max(1, maxLogs), disabled);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
