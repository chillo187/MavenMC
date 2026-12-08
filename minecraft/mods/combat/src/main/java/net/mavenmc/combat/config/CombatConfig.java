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
 * @param rollDistance         roll distance on flat ground in blocks (before Longfooted)
 * @param invulnerabilityTicks the player takes no damage for this many ticks after the roll starts (0 = off)
 * @param cooldownDisplay      client: when the stamina is shown (always, only while not full, never)
 * @param notReadySound        client: a quiet click when the roll key is pressed while no roll is ready
 * @param weaponMovesets       feature "weapon combos": weapons attack with the combos of their weapon type
 * @param weaponTypesByName    items of other mods get a weapon type from their id ({@code *_katana} → katana)
 * @param combatStances        client: players hold weapons in the combat stance of their weapon type
 * @param guardEnabled         feature "guard": holding the use key with a sword-like weapon blocks hits for stamina
 * @param baseStamina          the stamina every player starts with, in points (100 at most; bonuses add to it)
 * @param staminaRegen         stamina refill speed in percent (100 % = 5 points per second)
 * @param firstPersonView      client: what the combat animations show in first person
 * @param weaponTrails         client: a light streak follows the blade during attacks
 * @param staminaDisplay       client: how the stamina is shown (arrows, bar or wheel)
 * @param arrowColor           client: colour of the stamina arrows ({@code #rrggbb})
 * @param keyHint              client: the roll key is shown next to the arrows
 * @param keyHintSide          client: on which side of the arrows the roll key is shown
 * @param readySound           client: a sound when an arrow is full again
 * @param readyFlash           client: an arrow flashes when it is full again
 */
public record CombatConfig(boolean dodgeEnabled, int rollDistance, int invulnerabilityTicks, CooldownDisplay cooldownDisplay, boolean notReadySound, boolean weaponMovesets, boolean weaponTypesByName, boolean combatStances, boolean guardEnabled, int baseStamina, int staminaRegen, FirstPersonView firstPersonView, boolean weaponTrails, StaminaDisplay staminaDisplay, String arrowColor, boolean keyHint, KeyHintSide keyHintSide, boolean readySound, boolean readyFlash) {
    /** When the stamina is shown (client setting). */
    public enum CooldownDisplay {
        /** Only while it is not full. */
        WHILE_RECHARGING,
        /** Always while stamina is used on this server, also when full (default, like the other status bars). */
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
        /** One bar below the crosshair. */
        BAR,
        /** Arrows above the hunger bar, one per roll (default, owner decision 2026-12-08). */
        TILES
    }

    /** On which side of the stamina arrows the roll key is shown (client setting). */
    public enum KeyHintSide {
        LEFT,
        RIGHT
    }

    public static final String MOD_ID = "true_combat";
    public static final CombatConfig DEFAULTS = new CombatConfig(true, 3, 0, CooldownDisplay.ALWAYS, true, true, true, true, true, 40, 100, FirstPersonView.WEAPON_ONLY, true, StaminaDisplay.TILES, "#5488e3", true, KeyHintSide.LEFT, true, true);

    /** Dodge, attack and stamina settings (a record codec takes at most 16 fields). */
    private record First(boolean dodgeEnabled, int rollDistance, int invulnerabilityTicks, CooldownDisplay cooldownDisplay, boolean notReadySound, boolean weaponMovesets, boolean weaponTypesByName, boolean combatStances, boolean guardEnabled, int baseStamina, int staminaRegen, FirstPersonView firstPersonView, boolean weaponTrails) {
    }

    /** Display settings of the stamina arrows. */
    private record Second(StaminaDisplay staminaDisplay, String arrowColor, boolean keyHint, KeyHintSide keyHintSide, boolean readySound, boolean readyFlash) {
    }

    private static final MapCodec<First> FIRST = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(Codec.BOOL, "dodgeEnabled", DEFAULTS.dodgeEnabled()).forGetter(First::dodgeEnabled),
            ConfigField.of(Codec.intRange(1, 8), "rollDistance", DEFAULTS.rollDistance()).forGetter(First::rollDistance),
            ConfigField.of(Codec.intRange(0, 20), "invulnerabilityTicks", DEFAULTS.invulnerabilityTicks()).forGetter(First::invulnerabilityTicks),
            ConfigField.of(ConfigField.enumCodec(CooldownDisplay.class), "showStamina", DEFAULTS.cooldownDisplay()).forGetter(First::cooldownDisplay),
            ConfigField.of(Codec.BOOL, "notReadySound", DEFAULTS.notReadySound()).forGetter(First::notReadySound),
            ConfigField.of(Codec.BOOL, "weaponMovesets", DEFAULTS.weaponMovesets()).forGetter(First::weaponMovesets),
            ConfigField.of(Codec.BOOL, "weaponTypesByName", DEFAULTS.weaponTypesByName()).forGetter(First::weaponTypesByName),
            ConfigField.of(Codec.BOOL, "combatStances", DEFAULTS.combatStances()).forGetter(First::combatStances),
            ConfigField.of(Codec.BOOL, "guardEnabled", DEFAULTS.guardEnabled()).forGetter(First::guardEnabled),
            ConfigField.of(Codec.intRange(20, 100), "startStamina", DEFAULTS.baseStamina()).forGetter(First::baseStamina),
            ConfigField.of(Codec.intRange(10, 500), "staminaRegen", DEFAULTS.staminaRegen()).forGetter(First::staminaRegen),
            ConfigField.of(ConfigField.enumCodec(FirstPersonView.class), "firstPersonView", DEFAULTS.firstPersonView()).forGetter(First::firstPersonView),
            ConfigField.of(Codec.BOOL, "weaponTrails", DEFAULTS.weaponTrails()).forGetter(First::weaponTrails)
    ).apply(instance, First::new));

    private static final MapCodec<Second> SECOND = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ConfigField.of(ConfigField.enumCodec(StaminaDisplay.class), "staminaStyle", DEFAULTS.staminaDisplay()).forGetter(Second::staminaDisplay),
            ConfigField.of(Codec.STRING, "arrowColor", DEFAULTS.arrowColor()).forGetter(Second::arrowColor),
            ConfigField.of(Codec.BOOL, "keyHint", DEFAULTS.keyHint()).forGetter(Second::keyHint),
            ConfigField.of(ConfigField.enumCodec(KeyHintSide.class), "keyHintSide", DEFAULTS.keyHintSide()).forGetter(Second::keyHintSide),
            ConfigField.of(Codec.BOOL, "readySound", DEFAULTS.readySound()).forGetter(Second::readySound),
            ConfigField.of(Codec.BOOL, "readyFlash", DEFAULTS.readyFlash()).forGetter(Second::readyFlash)
    ).apply(instance, Second::new));

    public static final Codec<CombatConfig> CODEC = Codec.mapPair(FIRST, SECOND).xmap(
            pair -> new CombatConfig(pair.getFirst().dodgeEnabled(), pair.getFirst().rollDistance(), pair.getFirst().invulnerabilityTicks(), pair.getFirst().cooldownDisplay(), pair.getFirst().notReadySound(), pair.getFirst().weaponMovesets(), pair.getFirst().weaponTypesByName(), pair.getFirst().combatStances(), pair.getFirst().guardEnabled(), pair.getFirst().baseStamina(), pair.getFirst().staminaRegen(), pair.getFirst().firstPersonView(), pair.getFirst().weaponTrails(), pair.getSecond().staminaDisplay(), pair.getSecond().arrowColor(), pair.getSecond().keyHint(), pair.getSecond().keyHintSide(), pair.getSecond().readySound(), pair.getSecond().readyFlash()),
            config -> Pair.of(new First(config.dodgeEnabled(), config.rollDistance(), config.invulnerabilityTicks(), config.cooldownDisplay(), config.notReadySound(), config.weaponMovesets(), config.weaponTypesByName(), config.combatStances(), config.guardEnabled(), config.baseStamina(), config.staminaRegen(), config.firstPersonView(), config.weaponTrails()),
                    new Second(config.staminaDisplay(), config.arrowColor(), config.keyHint(), config.keyHintSide(), config.readySound(), config.readyFlash()))).codec();

    public static final ConfigSpec<CombatConfig> SPEC = ConfigSpec.of(MOD_ID, CODEC, DEFAULTS);

    public static final SettingsSchema<CombatConfig> SETTINGS = SettingsSchema.builder(CombatConfig.class)
            .category("dodge")
            .toggle("dodgeEnabled", CombatConfig::dodgeEnabled, CombatConfig::withDodgeEnabled)
            .intRange("rollDistance", 1, 8, CombatConfig::rollDistance, CombatConfig::withRollDistance)
            .intRange("invulnerabilityTicks", 0, 20, CombatConfig::invulnerabilityTicks, CombatConfig::withInvulnerabilityTicks)
            .category("attacks")
            .toggle("weaponMovesets", CombatConfig::weaponMovesets, CombatConfig::withWeaponMovesets)
            .toggle("weaponTypesByName", CombatConfig::weaponTypesByName, CombatConfig::withWeaponTypesByName)
            .category("stamina")
            .toggle("guardEnabled", CombatConfig::guardEnabled, CombatConfig::withGuardEnabled)
            .intRange("startStamina", 20, 100, CombatConfig::baseStamina, CombatConfig::withBaseStamina)
            .intRange("staminaRegen", 10, 500, CombatConfig::staminaRegen, CombatConfig::withStaminaRegen)
            .category("display")
            .choice("staminaStyle", StaminaDisplay.class, CombatConfig::staminaDisplay, CombatConfig::withStaminaDisplay)
            .choice("showStamina", CooldownDisplay.class, CombatConfig::cooldownDisplay, CombatConfig::withCooldownDisplay)
            .text("arrowColor", 7, CombatConfig::arrowColor, CombatConfig::withArrowColor)
            .toggle("keyHint", CombatConfig::keyHint, CombatConfig::withKeyHint)
            .choice("keyHintSide", KeyHintSide.class, CombatConfig::keyHintSide, CombatConfig::withKeyHintSide)
            .toggle("readySound", CombatConfig::readySound, CombatConfig::withReadySound)
            .toggle("readyFlash", CombatConfig::readyFlash, CombatConfig::withReadyFlash)
            .toggle("notReadySound", CombatConfig::notReadySound, CombatConfig::withNotReadySound)
            .toggle("combatStances", CombatConfig::combatStances, CombatConfig::withCombatStances)
            .choice("firstPersonView", FirstPersonView.class, CombatConfig::firstPersonView, CombatConfig::withFirstPersonView)
            .toggle("weaponTrails", CombatConfig::weaponTrails, CombatConfig::withWeaponTrails)
            .build();

    /** Whether the server uses stamina at all (guard or rolls). */
    public boolean staminaUsed() {
        return guardEnabled || dodgeEnabled;
    }

    /** The arrow colour as {@code 0xRRGGBB} (the default when the text is no valid colour). */
    public int arrowRgb() {
        String text = arrowColor.startsWith("#") ? arrowColor.substring(1) : arrowColor;
        if (text.length() == 6) {
            try {
                return Integer.parseInt(text, 16);
            } catch (NumberFormatException ignored) {
                // falls through to the default
            }
        }
        return 0x5488E3;
    }

    public CombatConfig withDodgeEnabled(boolean v) {
        return new CombatConfig(v, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withRollDistance(int v) {
        return new CombatConfig(dodgeEnabled, v, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withInvulnerabilityTicks(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, v, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withCooldownDisplay(CooldownDisplay v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, v, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withNotReadySound(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, v, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withWeaponMovesets(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, v, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withWeaponTypesByName(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, v, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withCombatStances(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, v, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withGuardEnabled(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, v, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withBaseStamina(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, v, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withStaminaRegen(int v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, v, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withFirstPersonView(FirstPersonView v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, v, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withWeaponTrails(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, v, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withStaminaDisplay(StaminaDisplay v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, v, arrowColor, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withArrowColor(String v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, v, keyHint, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withKeyHint(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, v, keyHintSide, readySound, readyFlash);
    }

    public CombatConfig withKeyHintSide(KeyHintSide v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, v, readySound, readyFlash);
    }

    public CombatConfig withReadySound(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, v, readyFlash);
    }

    public CombatConfig withReadyFlash(boolean v) {
        return new CombatConfig(dodgeEnabled, rollDistance, invulnerabilityTicks, cooldownDisplay, notReadySound, weaponMovesets, weaponTypesByName, combatStances, guardEnabled, baseStamina, staminaRegen, firstPersonView, weaponTrails, staminaDisplay, arrowColor, keyHint, keyHintSide, readySound, v);
    }
}
