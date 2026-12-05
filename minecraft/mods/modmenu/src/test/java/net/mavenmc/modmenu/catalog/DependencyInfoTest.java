package net.mavenmc.modmenu.catalog;

import static net.mavenmc.modmenu.catalog.DependencyInfo.Kind.BREAKS;
import static net.mavenmc.modmenu.catalog.DependencyInfo.Kind.CONFLICTS;
import static net.mavenmc.modmenu.catalog.DependencyInfo.Kind.RECOMMENDED;
import static net.mavenmc.modmenu.catalog.DependencyInfo.Kind.REQUIRED;
import static net.mavenmc.modmenu.catalog.DependencyInfo.Kind.SUGGESTED;
import static net.mavenmc.modmenu.catalog.DependencyInfo.Status.INCOMPATIBLE;
import static net.mavenmc.modmenu.catalog.DependencyInfo.Status.MISSING;
import static net.mavenmc.modmenu.catalog.DependencyInfo.Status.OK;
import static net.mavenmc.modmenu.catalog.DependencyInfo.Status.OPTIONAL_MISSING;
import static net.mavenmc.modmenu.catalog.DependencyInfo.Status.WRONG_VERSION;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DependencyInfoTest {
    @Test
    void requiredDependency() {
        assertEquals(OK, DependencyInfo.evaluate(REQUIRED, true, true));
        assertEquals(WRONG_VERSION, DependencyInfo.evaluate(REQUIRED, true, false));
        assertEquals(MISSING, DependencyInfo.evaluate(REQUIRED, false, false));
    }

    @Test
    void optionalDependencies() {
        assertEquals(OPTIONAL_MISSING, DependencyInfo.evaluate(RECOMMENDED, false, false));
        assertEquals(OK, DependencyInfo.evaluate(SUGGESTED, true, true));
        assertEquals(WRONG_VERSION, DependencyInfo.evaluate(RECOMMENDED, true, false));
    }

    @Test
    void conflictsAndBreaks() {
        assertEquals(INCOMPATIBLE, DependencyInfo.evaluate(BREAKS, true, true));
        assertEquals(OK, DependencyInfo.evaluate(BREAKS, true, false));
        assertEquals(OK, DependencyInfo.evaluate(CONFLICTS, false, false));
    }

    @Test
    void onlyRealProblemsAreFlagged() {
        assertTrue(new DependencyInfo("x", REQUIRED, "", null, MISSING).isProblem());
        assertFalse(new DependencyInfo("x", SUGGESTED, "", null, OPTIONAL_MISSING).isProblem());
    }
}
