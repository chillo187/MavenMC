package net.mavenmc.combat.client;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.mavenmc.combat.network.CombatModePayload;
import net.mavenmc.combat.network.CombatRulesPayload;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * Combat mode on the client (owner decision 2026-12-05): R switches between combat mode (weapon drawn: combos, guard,
 * stance) and travel mode (weapon sheathed – on the back or at the belt –, vanilla rules: mining, vanilla attacks, no
 * stance). Players start in combat mode; other players' modes come from the server.
 */
public final class CombatModeClient {
    private static boolean combat = true;
    /** Other players (entity ids) in travel mode. */
    private static final IntSet TRAVELLING = new IntOpenHashSet();

    private CombatModeClient() {
    }

    public static void reset() {
        combat = true;
        TRAVELLING.clear();
    }

    /** Whether the own player is in combat mode (or the server has no combos: nothing to switch). */
    public static boolean inCombatMode() {
        CombatRulesPayload rules = AttackClient.rules();
        return combat || rules == null || !rules.weaponMovesets();
    }

    /** Switches the own mode (R key). */
    public static void toggle(Minecraft minecraft) {
        CombatRulesPayload rules = AttackClient.rules();
        if (rules == null || !rules.weaponMovesets() || minecraft.player == null) {
            return;
        }
        combat = !combat;
        ClientPlayNetworking.send(new CombatModePayload(minecraft.player.getId(), combat));
    }

    public static void accept(CombatModePayload payload) {
        if (payload.combat()) {
            TRAVELLING.remove(payload.entityId());
        } else {
            TRAVELLING.add(payload.entityId());
        }
    }

    /** Whether the player with this entity id shows weapons sheathed. */
    public static boolean sheathed(int entityId) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.getId() == entityId) {
            return !inCombatMode();
        }
        return TRAVELLING.contains(entityId);
    }

    /** Whether an item is a weapon (has a weapon type): such items are sheathed in travel mode. */
    public static boolean isWeapon(ItemStack stack) {
        Minecraft minecraft = Minecraft.getInstance();
        CombatRulesPayload rules = AttackClient.rules();
        return !stack.isEmpty() && minecraft.level != null
                && WeaponTypes.of(minecraft.level.registryAccess(), stack, rules != null && rules.weaponTypesByName()).isPresent();
    }
}
