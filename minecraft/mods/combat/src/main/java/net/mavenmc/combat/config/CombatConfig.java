package net.mavenmc.combat.config;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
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
 * @param rollCooldown         seconds until one used roll is available again (before enchantments; hunger mode)
 * @param rollCharges          rolls available in a row (before enchantments; hunger mode)
 * @param rollHungerCost       exhaustion per roll in hundredths (vanilla: 4.00 exhaustion = one hunger point)
 * @param hungerBlocksRoll     no roll at 3 or fewer drumsticks, like sprinting (hunger mode)
 * @param invulnerabilityTicks the player takes no damage for this many ticks after the roll starts (0 = off)
 * @param cooldownDisplay      client: when the roll charges are shown below the crosshair
 * @param notReadySound        client: a quiet click when the roll key is pressed while no roll is ready
 * @param weaponMovesets       feature "weapon combos": weapons attack with the combos of their weapon type
 * @param weaponTypesByName    items of other mods get a weapon type from their id ({@code *_katana} → katana)
 * @param combatStances        client: players hold weapons in the combat stance of their weapon type
 * @param guardEnabled         feature "guard": holding the use key with a sword-like weapon blocks hits for stamina
 * @param rollCost             what a roll costs: stamina or hunger with charges and cooldown
 * @param rollStamina          stamina points per roll (a full wheel has 100)
 * @param baseStamina          the stamina wheel every player starts with, in points (full wheel 100; bonuses add to it)
 * @param staminaRegen         stamina refill speed in percent (100 % = 5 points per second)
 * @param weightPenalty        how much armor makes stamina costs higher, in percent
 * @param firstPersonView      client: what the combat animations show in first person
 * @param weaponTrails         client: a light streak follows the blade during attacks
 * @param staminaDisplay       client: how the stamina is shown (wheel, bar or arrows of 10 points)
 */
public record CombatConfig(boolean dodgeEnabled, int rollDistance, int rollCooldown, int rollCharges, int rollHungerCost, boolean hungerBlocksRoll, int invulnerabilityTicks, CooldownDisplay cooldownDisplay, boolean notReadySound, boolean weaponMovesets, boolean weaponTypesByName, boolean combatStances, boolean guardEnabled, RollCost rollCost, int rollStamina, int baseStamina, int staminaRegen, int weightPenalty, FirstPersonView firstPersonView, boolean weaponTrails, StaminaDisplay staminaDisplay) {
    /** When the cooldown display below the crosshair is visible (client setting). */
    public enum CooldownDisplay {
        /** Only while a roll is recharging (default). */
        WHILE_RECHARGING,
        /** Always while rolling is possible on this server. */
        ALWAYS,
        /** Never. */
        OFF
    }

    /** What the combat animations show in first person (client setting). */
    public enum FirstPersonView {
        /** Only the weapons move with the animation (default; nothing else covers the view). */
        WEAPON_ONLY,
        /** Arms and weapons together. */
        ARMS_AND_WEAPON,
        /** Vanilla first person; attacks are only seen in third person. */
        VANILLA
    }

    /** How the stamina is shown (client setting). */
    public enum StaminaDisplay {
        /** A ring next to the crosshair that grows with bonuses. */
        WHEEL,
        /** One bar below the crosshair (default, owner decision 2026-12-07). */
        BAR,
        /** Arrows below the crosshair, one per 10 stamina points. */
        TILES
    }

    /** What a dodge roll costs. */
    public enum RollCost {
        /** Stamina from the stamina wheel (default); no charges, no cooldown. */
        STAMINA,
        /** Hunger, with charges and a cooldown (True Dodge's original rules). */
        HUNGER
    }

    public static final String MOD_ID = "true_combat";
    public static final CombatConfig DEFAULTS = new CombatConfig(true, 3, 4, 1, 50, true, 0, CooldownDisplay.WHILE_RECHARGING, true, true, true, true, true, RollCost.STAMINA, 10, 25, 100, 100, FirstPersonView.WEAPON_ONLY, true, StaminaDisplay.BAR);

    /** Settings up to the combat stances (a record codec takes at most 16 fields). */
    private record First(boolean dodgeEnabled, int rollDistance, int rollCooldown, int rollCharges, int rollHungerCost, boolean hungerBlocksRoll, int invulnerabilityTicks, CooldownDisplay cooldownDisplay, boolean notReadySound, boolean weaponMovesets, boolean weaponTypesByName, boolean combatStances) {
    }

    /** Guard and stamina settings. */
    private record Second(boolean guardEnabled, RollCost rollCost, int rollStamina, int baseStamina, int staminaRegen, int weightPenalty, FirstPersonView firstPersonView, boolean weaponTrails, StaminaDisplay staminaDisplay) {
    }

    private static final MapCodec<First> FIRST = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "dodgeEnabled", DEFAULTS.dodgeEnabled()).forGetter(First::dodgeEnabled),
            ConfigField.of(Codec.intRange(1, 8), "rollDistance", DEFAULTS.rollDistance()).forGetter(First::rollDistance),
            ConfigField.of(Codec.intRange(1, 30), "rollCooldown", DEFAULTS.rollCooldown()).forGetter(First::rollCooldown),
            ConfigField.of(Codec.intRange(1, 5), "rollCharges", DEFAULTS.rollCharges()).forGetter(First::rollCharges),
            ConfigField.of(Codec.intRange(0, 400), "rollHungerCost", DEFAULTS.rollHungerCost()).forGetter(First::rollHungerCost),
            ConfigField.of(Codec.BOOL, "hungerBlocksRoll", DEFAULTS.hungerBlocksRoll()).forGetter(First::hungerBlocksRoll),
            ConfigField.of(Codec.intRange(0, 20), "invulnerabilityTicks", DEFAULTS.invulnerabilityTicks()).forGetter(First::invulnerabilityTicks),
            ConfigField.of(ConfigField.enumCodec(CooldownDisplay.class), "cooldownDisplay", DEFAULTS.cooldownDisplay()).forGetter(First::cooldownDisplay),
            ConfigField.of(Codec.BOOL, "notReadySound", DEFAULTS.notReadySound()).forGetter(First::notReadySound),
            ConfigField.of(Codec.BOOL, "weaponMovesets", DEFAULTS.weaponMovesets()).forGetter(First::weaponMovesets),
            ConfigField.of(Codec.BOOL, "weaponTypesByName", DEFAULTS.weaponTypesByName()).forGetter(First::weaponTypesByName),
            ConfigField.of(Codec.BOOL, "combatStances", DEFAULTS.combatStances()).forGetter(First::combatStances)
    ).apply(instance, First::new));

    private static final MapCodec<Second> SECOND = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "guardEnabled", DEFAULTS.guardEnabled()).forGetter(Second::guardEnabled),
            ConfigField.of(ConfigField.enumCodec(RollCost.class), "rollCost", DEFAULTS.rollCost()).forGetter(Second::rollCost),
            ConfigField.of(Codec.intRange(1, 50), "staminaPerRoll", DEFAULTS.rollStamina()).forGetter(Second::rollStamina),
            ConfigField.of(Codec.intRange(5, 100), "baseStamina", DEFAULTS.baseStamina()).forGetter(Second::baseStamina),
            ConfigField.of(Codec.intRange(10, 500), "staminaRegen", DEFAULTS.staminaRegen()).forGetter(Second::staminaRegen),
            ConfigField.of(Codec.intRange(0, 100), "weightPenalty", DEFAULTS.weightPenalty()).forGetter(Second::weightPenalty),
            ConfigField.of(ConfigField.enumCodec(FirstPersonView.class), "firstPersonView", DEFAULTS.firstPersonView()).forGetter(Second::firstPersonView),
            ConfigField.of(Codec.BOOL, "weaponTrails", DEFAULTS.weaponTrails()).forGetter(Second::weaponTrails),
            ConfigField.of(ConfigField.enumCodec(StaminaDisplay.class), "staminaDisplay", DEFAULTS.staminaDisplay()).forGetter(Second::staminaDisplay)
    ).apply(instance, Second::new));

    public static final Codec<CombatConfig> CODEC = Codec.mapPair(FIRST, SECOND).xmap(
            pair -> new CombatConfig(pair.getFirst().dodgeEnabled(), pair.getFirst().rollDistance(), pair.getFirst().rollCooldown(), pair.getFirst().rollCharges(), pair.getFirst().rollHungerCost(), pair.getFirst().hungerBlocksRoll(), pair.getFirst().invulnerabilityTicks(), pair.getFirst().cooldownDisplay(), pair.getFirst().notReadySound(), pair.getFirst().weaponMovesets(), pair.getFirst().weaponTypesByName(), pair.getFirst().combatStances(), pair.getSecond().guardEnabled(), pair.getSecond().rollCost(), pair.getSecond().rollStamina(), pair.getSecond().baseStamina(), pair.getSecond().staminaRegen(), pair.getSecond().weightPenalty(), pair.getSecond().firstPersonView(), pair.getSecond().weaponTrails(), pair.getSecond().staminaDisplay()),
            config -> Pair.of(new First(config.dodgeEnabled(), config.rollDistance(), config.rollCooldown(), config.rollCharges(), config.rollHungerCost(), config.hungerBlocksRoll(), config.invulnerabilityTicks(), config.cooldownDisplay(), config.notReadySound(), config.weaponMovesets(), config.weaponTypesByName(), config.combatStances()),
                    new Second(config.guardEnabled(), config.rollCost(), config.rollStamina(), config.baseStamina(), config.staminaRegen(), config.weightPenalty(), config.firstPersonView(), config.weaponTrails(), config.staminaDisplay()))).codec();

    public static final ConfigSpec<CombatConfig> SPEC = ConfigSpec.of(MOD_ID, CODEC, DEFAULTS);

    public static final SettingsSchema<CombatConfig> SETTINGS = SettingsSchema.builder(CombatConfig.class)
            .category("dodge")
            .toggle("dodgeEnabled", CombatConfig::dodgeEnabled, CombatConfig::withDodgeEnabled)
            .intRange("rollDistance", 1, 8, CombatConfig::rollDistance, CombatConfig::withRollDistance)
            .choice("rollCost", RollCost.class, CombatConfig::rollCost, CombatConfig::withRollCost)
            .intRange("staminaPerRoll", 1, 50, CombatConfig::rollStamina, CombatConfig::withRollStamina)
            .intRange("rollCooldown", 1, 30, CombatConfig::rollCooldown, CombatConfig::withRollCooldown)
            .intRange("rollCharges", 1, 5, CombatConfig::rollCharges, CombatConfig::withRollCharges)
            .intRange("rollHungerCost", 0, 400, CombatConfig::rollHungerCost, CombatConfig::withRollHungerCost)
            .toggle("hungerBlocksRoll", CombatConfig::hungerBlocksRoll, CombatConfig::withHungerBlocksRoll)
            .intRange("invulnerabilityTicks", 0, 20, CombatConfig::invulnerabilityTicks, CombatConfig::withInvulnerabilityTicks)
            .category("attacks")
            .toggle("weaponMovesets", CombatConfig::weaponMovesets, CombatConfig::withWeaponMovesets)
            .toggle("weaponTypesByName", CombatConfig::weaponTypesByName, CombatConfig::withWeaponTypesByName)
            .category("stamina")
            .toggle("guardEnabled", CombatConfig::guardEnabled, CombatConfig::withGuardEnabled)
            .intRange("baseStamina", 5, 100, CombatConfig::baseStamina, CombatConfig::withBaseStamina)
            .intRange("staminaRegen", 10, 500, CombatConfig::staminaRegen, CombatConfig::withStaminaRegen)
            .intRange("weightPenalty", 0, 100, CombatConfig::weightPenalty, CombatConfig::withWeightPenalty)
            .category("display")
            .choice("staminaDisplay", StaminaDisplay.class, CombatConfig::staminaDisplay, CombatConfig::withStaminaDisplay)
            .choice("cooldownDisplay", CooldownDisplay.class, CombatConfig::cooldownDisplay, CombatConfig::withCooldownDisplay)
            .toggle("notReadySound", CombatConfig::notReadySound, CombatConfig::withNotReadySound)
            .toggle("combatStances", CombatConfig::combatStances, CombatConfig::withCombatStances)
            .choice("firstPersonView", FirstPersonView.class, CombatConfig::firstPersonView, CombatConfig::withFirstPersonView)
            .toggle("weaponTrails", CombatConfig::weaponTrails, CombatConfig::withWeaponTrails)
            .build();

    /** Whether the server uses stamina at all (guard or rolls that cost stamina). */
    public boolean staminaUsed() {
        return guardEnabled || (dodgeEnabled && rollCost == RollCost.STAMINA);
    }

    public CombatConfig withDodgeEnabled(boolean v) {
        return new CombatConfig(v, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withRollDistance(int v) {
        return new CombatConfig(dodgeEnabled, v, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withRollCooldown(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, v, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withRollCharges(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, v, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withRollHungerCost(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, v, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withHungerBlocksRoll(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, v, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withInvulnerabilityTicks(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, v, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withCooldownDisplay(CooldownDisplay v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, v, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withNotReadySound(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, v, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withWeaponMovesets(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, v, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withWeaponTypesByName(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, v, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withCombatStances(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, v, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withGuardEnabled(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, v, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withRollCost(RollCost v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, v, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withRollStamina(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, v, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withBaseStamina(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, v, staminaRegen, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withStaminaRegen(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, v, weightPenalty, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withWeightPenalty(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, v, firstPersonView, weaponTrails, staminaDisplay);
    }

    public CombatConfig withFirstPersonView(FirstPersonView v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, v, weaponTrails, staminaDisplay);
    }

    public CombatConfig withWeaponTrails(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, v, staminaDisplay);
    }

    public CombatConfig withStaminaDisplay(StaminaDisplay v) {
        return new CombatConfig(dodgeEnabled, rollDistance, rollCooldown, rollCharges, rollHungerCost, hungerBlocksRoll, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, rollCost, rollStamina, baseStamina, staminaRegen, weightPenalty, firstPersonView, weaponTrails, v);
    }
}
