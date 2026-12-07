package net.mavenmc.combat.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.mavenmc.core.settings.ManagedConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CombatConfigTest {
    @TempDir
    Path dir;

    @Test
    void defaultsMatchTheSpec() {
        CombatConfig defaults = CombatConfig.DEFAULTS;
        assertTrue(defaults.dodgeEnabled());
        assertEquals(3, defaults.rollDistance());
        assertEquals(4, defaults.rollCooldown());
        assertEquals(1, defaults.rollCharges());
        assertEquals(50, defaults.rollHungerCost());
        assertTrue(defaults.hungerBlocksRoll());
        assertEquals(0, defaults.invulnerabilityTicks());
        assertEquals(CombatConfig.CooldownDisplay.WHILE_RECHARGING, defaults.cooldownDisplay());
        assertTrue(defaults.notReadySound());
        assertTrue(defaults.combatStances());
        assertTrue(defaults.guardEnabled());
        assertEquals(CombatConfig.RollCost.STAMINA, defaults.rollCost(), "rolls cost stamina");
        assertEquals(10, defaults.rollStamina(), "a roll costs 10 points: two from the 25 starting points, ten from a full wheel");
        assertEquals(CombatConfig.StaminaDisplay.WHEEL, defaults.staminaDisplay());
        assertEquals(25, defaults.baseStamina(), "a quarter of the full wheel");
    }

    @Test
    void roundTripThroughTheFile() throws Exception {
        Path file = dir.resolve("true_combat.json");
        ManagedConfig<CombatConfig> config = ManagedConfig.load(CombatConfig.MOD_ID, CombatConfig.SPEC, CombatConfig.SETTINGS, file);
        CombatConfig changed = CombatConfig.DEFAULTS.withRollDistance(5).withRollCharges(2).withDodgeEnabled(false)
                .withCooldownDisplay(CombatConfig.CooldownDisplay.ALWAYS);
        assertTrue(config.save(changed).isEmpty());
        assertTrue(Files.readString(file, StandardCharsets.UTF_8).contains("\"rollDistance\": 5"));
        assertEquals(changed, ManagedConfig.load(CombatConfig.MOD_ID, CombatConfig.SPEC, CombatConfig.SETTINGS, file).get());
    }

    @Test
    void outOfRangeValuesAreRejected() {
        ManagedConfig<CombatConfig> config = ManagedConfig.load(CombatConfig.MOD_ID, CombatConfig.SPEC, CombatConfig.SETTINGS,
                dir.resolve("true_combat.json"));
        assertTrue(config.validate(CombatConfig.DEFAULTS.withRollDistance(50)).isPresent());
        assertTrue(config.validate(CombatConfig.DEFAULTS.withRollCharges(0)).isPresent());
    }
}
