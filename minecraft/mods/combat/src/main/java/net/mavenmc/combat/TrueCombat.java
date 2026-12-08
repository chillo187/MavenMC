package net.mavenmc.combat;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.mavenmc.combat.command.CombatCommands;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.dodge.DodgeAttributes;
import net.mavenmc.combat.dodge.DodgeServer;
import net.mavenmc.combat.network.CombatNetworking;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.mavenmc.core.settings.ManagedConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entrypoint of True Combat. Gameplay decisions run on the server (integrated or dedicated). */
public final class TrueCombat implements ModInitializer {
    public static final String MOD_ID = CombatConfig.MOD_ID;
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static ManagedConfig<CombatConfig> config;

    /** Current settings (editable in game via the True settings screen). */
    public static CombatConfig config() {
        return config == null ? CombatConfig.DEFAULTS : config.get();
    }

    /**
     * Whether another combat mod that animates attacks is installed. Then the True Combat
     * attack engine stays off (plan decision 11); roll and other features keep working.
     */
    public static boolean foreignCombatModLoaded() {
        return FOREIGN_COMBAT_MOD;
    }

    private static final boolean FOREIGN_COMBAT_MOD = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("bettercombat")
            || net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("epicfight");

    /** The managed config (for saving and reloading). */
    public static ManagedConfig<CombatConfig> managedConfig() {
        return config;
    }

    @Override
    public void onInitialize() {
        config = ManagedConfig.register(MOD_ID, CombatConfig.SPEC, CombatConfig.SETTINGS);
        DodgeAttributes.initialize();
        net.mavenmc.combat.stamina.StaminaAttributes.initialize();
        net.mavenmc.combat.attack.CombatSounds.initialize();
        WeaponTypes.initialize();
        net.mavenmc.combat.weapon.SheathedWeapons.initialize();
        // Sheathed weapons drop (or stay with keepInventory) like the rest of the inventory.
        ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
            if (entity instanceof ServerPlayer player) {
                net.mavenmc.combat.attack.SheathServer.beforeDeath(player, source,
                        player.level().getGameRules().get(net.minecraft.world.level.gamerules.GameRules.KEEP_INVENTORY));
            }
            return true;
        });
        if (FOREIGN_COMBAT_MOD) {
            LOGGER.warn("[{}] Another combat mod is installed: the True Combat weapon combos stay off.", MOD_ID);
        }
        CombatNetworking.initialize();
        CombatCommands.register();
        // Optional invulnerability during a roll (spec D9, off by default); damage that ignores invulnerability
        // (void, /kill) still applies.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer player && DodgeServer.isInvulnerable(player)
                        && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)));
        // Guard: blocked hits do no damage; the stamina pays for them.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) ->
                !(entity instanceof ServerPlayer player && net.mavenmc.combat.guard.GuardServer.tryBlock(player, source, config.get())));
        config.addListener(updated -> CombatNetworking.sendStateToAll());
        LOGGER.info("[{}] Initialized (dodge roll {}).", MOD_ID, config.get().dodgeEnabled() ? "on" : "off");
    }
}
