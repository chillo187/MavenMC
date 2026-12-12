package net.mavenmc.essentials.stacking;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.essentials.building.BuildRules;
import net.mavenmc.essentials.building.BuildRulesPayload;
import net.mavenmc.essentials.config.BuildSettings;
import net.mavenmc.essentials.config.EssentialsConfig;
import net.mavenmc.essentials.config.StackSettings;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Server side of packages E6 and B2/B3: takes the stack sizes and building rules from the config and tells the players. */
public final class Stacking {
    private static MinecraftServer server;

    private Stacking() {
    }

    public static void register(ManagedConfig<EssentialsConfig> config) {
        PayloadTypeRegistry.clientboundPlay().register(StackSizesPayload.TYPE, StackSizesPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(BuildRulesPayload.TYPE, BuildRulesPayload.CODEC);
        ServerLifecycleEvents.SERVER_STARTING.register(started -> {
            server = started;
            StackSizes.set(values(config.get().stacks()));
            BuildRules.set(rules(config.get()));
        });
        // After saving: until then the saved stacks must keep their size.
        ServerLifecycleEvents.SERVER_STOPPED.register(stopped -> {
            server = null;
            StackSizes.set(StackSizes.VANILLA);
            BuildRules.set(BuildRules.VANILLA);
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, joined) -> send(handler.getPlayer()));
        config.addListener(changed -> {
            MinecraftServer running = server;
            if (running != null) {
                running.execute(() -> {
                    StackSizes.set(values(changed.stacks()));
                    BuildRules.set(rules(changed));
                    running.getPlayerList().getPlayers().forEach(Stacking::send);
                });
            }
        });
    }

    private static StackSizes.Values values(StackSettings settings) {
        return new StackSizes.Values(settings.potionStackSize(), settings.stewStackSize(), settings.throwCooldown());
    }

    private static BuildRules.Rules rules(EssentialsConfig config) {
        BuildSettings settings = config.build();
        return new BuildRules.Rules(settings.freeLadders(), settings.climbableChains(), settings.extendDownward(), settings.connectFences(),
                config.gameplay().armorLimit40(), settings.armorStandMenu());
    }

    private static void send(ServerPlayer player) {
        if (ServerPlayNetworking.canSend(player, BuildRulesPayload.TYPE)) {
            BuildRules.Rules rules = BuildRules.current();
            ServerPlayNetworking.send(player, new BuildRulesPayload(rules.freeLadders(), rules.climbableChains(), rules.extendDownward(),
                    rules.connectFences(), rules.armorLimit40(), rules.armorStandMenu()));
        }
        if (ServerPlayNetworking.canSend(player, StackSizesPayload.TYPE)) {
            StackSizes.Values values = StackSizes.current();
            ServerPlayNetworking.send(player, new StackSizesPayload(values.potions(), values.stews(), values.throwCooldown()));
        }
    }
}
