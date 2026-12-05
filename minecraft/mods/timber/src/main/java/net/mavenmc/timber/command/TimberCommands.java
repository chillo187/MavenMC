package net.mavenmc.timber.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.Locale;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.mavenmc.timber.TrueTimber;
import net.mavenmc.timber.config.TimberConfig;
import net.mavenmc.timber.network.TimberNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import com.mojang.serialization.Codec;

/**
 * {@code /truetimber on|off} – every player switches True Timber for themselves (spec T13, saved per player).
 * {@code /truetimber mode instant|shift_down|fall} – operators change the felling style (saved to the config).
 */
public final class TimberCommands {
    /** Per-player switch; absent means "on". Kept on death. */
    public static final AttachmentType<Boolean> DISABLED = AttachmentRegistry.create(
            Identifier.fromNamespaceAndPath("true_timber", "disabled"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath());

    private TimberCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
    }

    /** Whether the player switched True Timber off for themselves. */
    public static boolean isDisabled(ServerPlayer player) {
        return Boolean.TRUE.equals(player.getAttached(DISABLED));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> mode = Commands.literal("mode")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
        for (TimberConfig.FellingMode value : TimberConfig.FellingMode.values()) {
            mode.then(Commands.literal(value.name().toLowerCase(Locale.ROOT)).executes(context -> setMode(context.getSource(), value)));
        }
        dispatcher.register(Commands.literal("truetimber")
                .then(Commands.literal("on").executes(context -> setEnabled(context.getSource(), true)))
                .then(Commands.literal("off").executes(context -> setEnabled(context.getSource(), false)))
                .then(mode));
    }

    private static int setEnabled(CommandSourceStack source, boolean enabled) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.translatable("true_timber.command.players_only"));
            return 0;
        }
        setEnabled(player, enabled);
        return 1;
    }

    /** Switches True Timber on or off for the player and tells them. */
    public static void setEnabled(ServerPlayer player, boolean enabled) {
        if (enabled) {
            player.removeAttached(DISABLED);
        } else {
            player.setAttached(DISABLED, true);
        }
        player.sendOverlayMessage(Component.translatable(enabled ? "true_timber.command.on" : "true_timber.command.off"));
        TimberNetworking.sendSettings(player);
    }


    private static int setMode(CommandSourceStack source, TimberConfig.FellingMode mode) {
        TimberConfig updated = TrueTimber.config().withFellingMode(mode);
        return TrueTimber.managedConfig().save(updated).map(error -> {
            source.sendFailure(Component.literal(error));
            return 0;
        }).orElseGet(() -> {
            source.sendSuccess(() -> Component.translatable("true_timber.command.mode",
                    Component.translatable("true_timber.config.fellingMode." + mode.name().toLowerCase(Locale.ROOT))), true);
            return 1;
        });
    }
}
