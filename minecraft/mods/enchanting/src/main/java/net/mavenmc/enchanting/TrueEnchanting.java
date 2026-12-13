package net.mavenmc.enchanting;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.enchanting.config.EnchantingConfig;
import net.mavenmc.enchanting.effect.ArmorReactions;
import net.mavenmc.enchanting.effect.AutoSmelt;
import net.mavenmc.enchanting.effect.Beheading;
import net.mavenmc.enchanting.effect.Replenish;
import net.mavenmc.enchanting.effect.VeinMiner;
import net.mavenmc.enchanting.effect.TrueEnchantments;
import net.mavenmc.enchanting.network.LevelPayload;
import net.mavenmc.enchanting.network.RerollPayload;
import net.mavenmc.enchanting.network.RulesPayload;
import net.mavenmc.enchanting.table.LevelChoice;
import net.mavenmc.enchanting.table.Reroll;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint of True Enchanting (server and client): settings, the reroll request and the rules the
 * client needs for the enchanting table (docs/specs/TRUE_ENCHANTING.md).
 */
public final class TrueEnchanting implements ModInitializer {
    public static final String MOD_ID = EnchantingConfig.MOD_ID;
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ManagedConfig<EnchantingConfig> config;
    private static volatile MinecraftServer server;

    /** The current settings (defaults before the mod is initialised, e.g. in unit tests). */
    public static EnchantingConfig config() {
        return config == null ? EnchantingConfig.DEFAULTS : config.get();
    }

    /** The settings object (game tests change values through it). */
    public static ManagedConfig<EnchantingConfig> managedConfig() {
        return config;
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        config = ManagedConfig.register(MOD_ID, EnchantingConfig.SPEC, EnchantingConfig.SETTINGS);
        TrueEnchantments.register();
        LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> Beheading.addHead(context, drops));
        LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> AutoSmelt.smeltDrops(context, drops));
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            Replenish.afterBreak(level, player, pos, state);
            VeinMiner.afterBreak(level, player, pos, state);
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) ->
                ArmorReactions.afterDamage(entity, source, taken, blocked));

        PayloadTypeRegistry.serverboundPlay().register(RerollPayload.TYPE, RerollPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(RulesPayload.TYPE, RulesPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(LevelPayload.TYPE, LevelPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RerollPayload.TYPE, (payload, context) -> Reroll.reroll(context.player()));
        ServerPlayNetworking.registerGlobalReceiver(LevelPayload.TYPE, (payload, context) -> LevelChoice.choose(context.player(), payload.shelves()));
        ServerPlayConnectionEvents.JOIN.register((handler, sender, s) ->
                ServerPlayNetworking.send(handler.getPlayer(), RulesPayload.of(config())));
        ServerLifecycleEvents.SERVER_STARTED.register(s -> server = s);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);
        config.addListener(changed -> sendRulesToAll());

        LOGGER.info("[{}] Common initialization complete.", MOD_ID);
    }

    /** Sends the current rules to every player (after the settings changed). */
    private static void sendRulesToAll() {
        MinecraftServer current = server;
        if (current == null) {
            return;
        }
        current.execute(() -> {
            for (ServerPlayer player : current.getPlayerList().getPlayers()) {
                ServerPlayNetworking.send(player, RulesPayload.of(config()));
            }
        });
    }
}
