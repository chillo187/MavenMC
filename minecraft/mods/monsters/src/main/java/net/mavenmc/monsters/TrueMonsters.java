package net.mavenmc.monsters;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.mavenmc.monsters.magmamonitor.MagmaMonitors;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTabs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint of True Monsters (server and client): own vanilla-style monsters (docs/specs/TRUE_MONSTERS.md).
 * First monster: the Magma Monitor (working name, owner concept sheet 2026-12-12).
 */
public final class TrueMonsters implements ModInitializer {
    public static final String MOD_ID = "true_monsters";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        MagmaMonitors.register();
        // Spawn eggs sit in the vanilla spawn egg tab, like every other mob's.
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.SPAWN_EGGS)
                .register(output -> output.accept(MagmaMonitors.spawnEgg));
        LOGGER.info("[{}] Common initialization complete.", MOD_ID);
    }
}
