package net.mavenmc.modmenu.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.mavenmc.core.config.ConfigLoader;
import net.mavenmc.modmenu.catalog.ModQuery;
import org.junit.jupiter.api.Test;

class ModMenuConfigTest {
    @Test
    void defaultsAreValid() {
        assertTrue(ConfigLoader.validate(ModMenuConfig.SPEC, ModMenuConfig.DEFAULTS).isEmpty());
    }

    @Test
    void atLeastOneModsButtonMustStayOn() {
        ModMenuConfig titleOnly = new ModMenuConfig(true, false, 45, ModQuery.Scope.ALL, ModQuery.Sort.NAME_ASCENDING, false, true);
        ModMenuConfig none = new ModMenuConfig(false, false, 45, ModQuery.Scope.ALL, ModQuery.Sort.NAME_ASCENDING, false, true);

        assertTrue(ConfigLoader.validate(ModMenuConfig.SPEC, titleOnly).isEmpty());
        assertTrue(ConfigLoader.validate(ModMenuConfig.SPEC, none).orElseThrow().contains("Mods button"));
    }

    @Test
    void initialQueryUsesDefaults() {
        assertEquals(ModQuery.DEFAULT, ModMenuConfig.DEFAULTS.initialQuery());
    }
}
