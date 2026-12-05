package net.mavenmc.combat.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.mavenmc.core.config.ConfigField;
import net.mavenmc.core.config.ConfigSpec;
import net.mavenmc.core.settings.SettingsSchema;

/**
 * Settings of True Combat, stored in {@code config/true_combat.json}. Every mechanic ("feature") has its own
 * on/off switch (spec C1). On a dedicated server the server's file applies to everyone.
 *
 * @param dodgeEnabled         feature "dodge roll" is active
 * @param rollDistance         roll distance on flat ground in blocks (before enchantments)
 * @param rollCooldown         seconds until one used roll is available again (before enchantments)
 * @param rollCharges          rolls available in a row (before enchantments)
 * @param rollHungerCost       exhaustion per roll in hundredths (vanilla: 4.00 exhaustion = one hunger point)
 * @param hungerBlocksRoll     no roll at 3 or fewer drumsticks, like sprinting
 * @param invulnerabilityTicks the player takes no damage for this many ticks after the roll starts (0 = off)
 * @param cooldownDisplay      client: when the roll charges are shown below the crosshair
 * @param notReadySound        client: a quiet click when the roll key is pressed while no roll is ready
 * @param weaponMovesets       feature "weapon combos": weapons attack with the combos of their weapon type
 * @param weaponTypesByName    items of other mods get a weapon type from their id ({@code *_katana} → katana)
 * @param combatStances        client: players hold weapons in the combat stance of their weapon type
 */
public record CombatConfig(boolean dodgeEnabled, int rollDistance, int rollCooldown, int rollCharges, int rollHungerCost,
                           boolean hungerBlocksRoll, int invulnerabilityTicks, CooldownDisplay cooldownDisplay,
                           boolean notReadySound, boolean weaponMovesets, boolean weaponTypesByName, boolean combatStances) {
    /** When the cooldown display below the crosshair is visible (client setting). */
    public enum CooldownDisplay {
        /** Only while a roll is recharging (default). */
        WHILE_RECHARGING,
        /** Always while rolling is possible on this server. */
        ALWAYS,
        /** Never. */
        OFF
    }

    public static final String MOD_ID = "true_combat";
    public static final CombatConfig DEFAULTS = new CombatConfig(true, 3, 4, 1, 50, true, 0,
            CooldownDisplay.WHILE_RECHARGING, true, true, true, true);

    public static final Codec<CombatConfig> CODEC = RecordCodecBuilder.<CombatConfig>create(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "dodgeEnabled", DEFAULTS.dodgeEnabled()).forGetter(CombatConfig::dodgeEnabled),
            ConfigField.of(Codec.intRange(1, 8), "rollDistance", DEFAULTS.rollDistance()).forGetter(CombatConfig::rollDistance),
            ConfigField.of(Codec.intRange(1, 30), "rollCooldown", DEFAULTS.rollCooldown()).forGetter(CombatConfig::rollCooldown),
            ConfigField.of(Codec.intRange(1, 5), "rollCharges", DEFAULTS.rollCharges()).forGetter(CombatConfig::rollCharges),
            ConfigField.of(Codec.intRange(0, 400), "rollHungerCost", DEFAULTS.rollHungerCost()).forGetter(CombatConfig::rollHungerCost),
            ConfigField.of(Codec.BOOL, "hungerBlocksRoll", DEFAULTS.hungerBlocksRoll()).forGetter(CombatConfig::hungerBlocksRoll),
            ConfigField.of(Codec.intRange(0, 20), "invulnerabilityTicks", DEFAULTS.invulnerabilityTicks()).forGetter(CombatConfig::invulnerabilityTicks),
            ConfigField.of(ConfigField.enumCodec(CooldownDisplay.class), "cooldownDisplay", DEFAULTS.cooldownDisplay()).forGetter(CombatConfig::cooldownDisplay),
            ConfigField.of(Codec.BOOL, "notReadySound", DEFAULTS.notReadySound()).forGetter(CombatConfig::notReadySound),
            ConfigField.of(Codec.BOOL, "weaponMovesets", DEFAULTS.weaponMovesets()).forGetter(CombatConfig::weaponMovesets),
            ConfigField.of(Codec.BOOL, "weaponTypesByName", DEFAULTS.weaponTypesByName()).forGetter(CombatConfig::weaponTypesByName),
            ConfigField.of(Codec.BOOL, "combatStances", DEFAULTS.combatStances()).forGetter(CombatConfig::combatStances)
    ).apply(instance, CombatConfig::new));

    public static final ConfigSpec<CombatConfig> SPEC = ConfigSpec.of(MOD_ID, CODEC, DEFAULTS);

    public static final SettingsSchema<CombatConfig> SETTINGS = SettingsSchema.builder(CombatConfig.class)
            .category("dodge")
            .toggle("dodgeEnabled", CombatConfig::dodgeEnabled, CombatConfig::withDodgeEnabled)
            .intRange("rollDistance", 1, 8, CombatConfig::rollDistance, CombatConfig::withRollDistance)
            .intRange("rollCooldown", 1, 30, CombatConfig::rollCooldown, CombatConfig::withRollCooldown)
            .intRange("rollCharges", 1, 5, CombatConfig::rollCharges, CombatConfig::withRollCharges)
            .intRange("rollHungerCost", 0, 400, CombatConfig::rollHungerCost, CombatConfig::withRollHungerCost)
            .toggle("hungerBlocksRoll", CombatConfig::hungerBlocksRoll, CombatConfig::withHungerBlocksRoll)
            .intRange("invulnerabilityTicks", 0, 20, CombatConfig::invulnerabilityTicks, CombatConfig::withInvulnerabilityTicks)
            .category("attacks")
            .toggle("weaponMovesets", CombatConfig::weaponMovesets, CombatConfig::withWeaponMovesets)
            .toggle("weaponTypesByName", CombatConfig::weaponTypesByName, CombatConfig::withWeaponTypesByName)
            .category("display")
            .choice("cooldownDisplay", CooldownDisplay.class, CombatConfig::cooldownDisplay, CombatConfig::withCooldownDisplay)
            .toggle("notReadySound", CombatConfig::notReadySound, CombatConfig::withNotReadySound)
            .toggle("combatStances", CombatConfig::combatStances, CombatConfig::withCombatStances)
            .build();

    public CombatConfig withDodgeEnabled(boolean v) {
        return new CombatConfig(v, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances);
    }

    public CombatConfig withRollDistance(int v) {
        return new CombatConfig(dodgeEnabled, v, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances);
    }

    public CombatConfig withRollCooldown(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, v, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances);
    }

    public CombatConfig withRollCharges(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, v, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances);
    }

    public CombatConfig withRollHungerCost(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, v, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances);
    }

    public CombatConfig withHungerBlocksRoll(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, v, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances);
    }

    public CombatConfig withInvulnerabilityTicks(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, v, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances);
    }

    public CombatConfig withCooldownDisplay(CooldownDisplay v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, v, notReadySound, weaponMovesets, weaponTypesByName, combatStances);
    }

    public CombatConfig withNotReadySound(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, v, weaponMovesets, weaponTypesByName, combatStances);
    }

    public CombatConfig withWeaponMovesets(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, v, weaponTypesByName, combatStances);
    }

    public CombatConfig withWeaponTypesByName(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, v, combatStances);
    }

    public CombatConfig withCombatStances(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, v);
    }
}
