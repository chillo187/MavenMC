package net.mavenmc.testmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.mavenmc.core.TrueCore;
import net.mavenmc.core.settings.ManagedConfig;
import net.mavenmc.testmod.config.TestModConfig;
import net.mavenmc.testmod.network.TestModNetworking;
import net.mavenmc.testmod.registry.ModBlocks;
import net.mavenmc.testmod.registry.ModItems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint of the technical test mod. Runs on the client and the dedicated server.
 */
public final class TestMod implements ModInitializer {
    public static final String MOD_ID = "true_testmod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ManagedConfig<TestModConfig> config;

    /** Creates an identifier in this mod's namespace, e.g. {@code true_testmod:test_item}. */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    /** Current config values (editable in game via the True settings screen). */
    public static TestModConfig config() {
        return config == null ? TestModConfig.DEFAULTS : config.get();
    }

    @Override
    public void onInitialize() {
        config = ManagedConfig.register(MOD_ID, TestModConfig.SPEC, TestModConfig.SETTINGS);

        ModBlocks.initialize();
        ModItems.initialize();
        TestModNetworking.initialize();

        // Server side (dedicated or integrated): greet joining players according to the server's config.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            TestModConfig current = config();
            if (current.welcomeMessageEnabled()) {
                handler.getPlayer().sendSystemMessage(Component.literal(current.welcomeMessage())
                        .withStyle(current.welcomeColor().formatting()));
            }
        });

        LOGGER.info("[{}] Common initialization complete (using true_core {}).", MOD_ID, TrueCore.version());
    }
}
