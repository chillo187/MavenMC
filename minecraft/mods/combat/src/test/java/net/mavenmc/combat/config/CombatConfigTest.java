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
        assertEquals(0, defaults.invulnerabilityTicks());
        assertEquals(CombatConfig.CooldownDisplay.ALWAYS, defaults.cooldownDisplay(), "shown like the other status bars");
        assertTrue(defaults.notReadySound());
        assertTrue(defaults.combatStances());
        assertTrue(defaults.guardEnabled());
        assertEquals(CombatConfig.StaminaDisplay.TILES, defaults.staminaDisplay(), "arrows by default");
        assertEquals(40, defaults.baseStamina(), "two arrows (rolls) from the start");
        assertEquals(0x5488E3, defaults.arrowRgb());
        assertTrue(defaults.keyHint());
        assertEquals(CombatConfig.KeyHintSide.LEFT, defaults.keyHintSide());
    }

    @Test
    void roundTripThroughTheFile() throws Exception {
        Path file = dir.resolve("true_combat.json");
        ManagedConfig<CombatConfig> config = ManagedConfig.load(CombatConfig.MOD_ID, CombatConfig.SPEC, CombatConfig.SETTINGS, file);
        CombatConfig changed = CombatConfig.DEFAULTS.withRollDistance(5).withArrowColor("#ff0000").withDodgeEnabled(false)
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
        assertTrue(config.validate(CombatConfig.DEFAULTS.withBaseStamina(10)).isPresent(), "less than one roll");
    }

    @Test
    void invalidArrowColourFallsBack() {
        assertEquals(0x5488E3, CombatConfig.DEFAULTS.withArrowColor("blue").arrowRgb());
        assertEquals(0xFF0000, CombatConfig.DEFAULTS.withArrowColor("#ff0000").arrowRgb());
    }
}
