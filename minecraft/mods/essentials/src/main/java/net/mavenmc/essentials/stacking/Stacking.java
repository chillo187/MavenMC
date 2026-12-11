package net.mavenmc.essentials.stacking;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.essentials.config.EssentialsConfig;
import net.mavenmc.essentials.config.StackSettings;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Server side of package E6: takes the stack sizes from the config and tells the players. */
public final class Stacking {
    private static MinecraftServer server;

    private Stacking() {
    }

    public static void register(ManagedConfig<EssentialsConfig> config) {
        PayloadTypeRegistry.clientboundPlay().register(StackSizesPayload.TYPE, StackSizesPayload.CODEC);
        ServerLifecycleEvents.SERVER_STARTING.register(started -> {
            server = started;
            StackSizes.set(values(config.get().stacks()));
        });
        // After saving: until then the saved stacks must keep their size.
        ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> {
            server = null;
            StackSizes.set(StackSizes.VANILLA);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, joined) -> send(handler.getPlayer()));
        config.addListener(changed -> {
            MinecraftServer running = server;
            if (running != null) {
                running.execute(() -> {
                    StackSizes.set(values(changed.stacks()));
                    running.getPlayerList().getPlayers().forEach(Stacking::send);
                });
            }
        });
    }

    private static StackSizes.Values values(StackSettings settings) {
        return new StackSizes.Values(settings.potionStackSize(), settings.stewStackSize(), settings.throwCooldown());
    }

    private static void send(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, StackSizesPayload.TYPE)) {
            StackSizes.Values values = StackSizes.current();
            ServerPlayNetworking.send(player, new StackSizesPayload(values.potions(), values.stews(), values.throwCooldown()));
        }
    }
}
