package net.mavenmc.modmenu.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ModCatalogGroupingTest {
    private static ModInfo mod(String id, Set<Badge> badges) {
        return new ModInfo(id, id, "1", "", List.of(), badges, null, null);
    }

    @Test
    void fabricModulesBecomeLibraryChildrenOfFabricApi() {
        ModInfo result = ModCatalog.applyGrouping(mod("fabric-networking-api-v1", Set.of()), null, true);

        assertEquals("fabric-api", result.parentId());
        assertTrue(result.has(Badge.LIBRARY));
    }

    @Test
    void fabricApiItselfIsALibraryWithoutParent() {
        ModInfo result = ModCatalog.applyGrouping(mod("fabric-api", Set.of()), null, true);

        assertNull(result.parentId());
        assertTrue(result.has(Badge.LIBRARY));
    }

    @Test
    void fabricPrefixWithoutFabricApiStaysTopLevel() {
        ModInfo result = ModCatalog.applyGrouping(mod("fabric-something", Set.of()), null, false);

        assertNull(result.parentId());
    }

    @Test
    void bundledModBecomesLibraryChildOfContainer() {
        ModInfo result = ModCatalog.applyGrouping(mod("some_lib", Set.of()), "big_mod", true);

        assertEquals("big_mod", result.parentId());
        assertTrue(result.has(Badge.LIBRARY));
    }

    @Test
    void bundledTrueCoreStaysVisible() {
        ModInfo core = mod("true_core", Set.of(Badge.TRUE));

        assertSame(core, ModCatalog.applyGrouping(core, "true_modmenu", true));
    }

    @Test
    void groupedFabricModulesAreHiddenByDefault() {
        List<ModInfo> mods = List.of(
                ModCatalog.applyGrouping(mod("fabric-api", Set.of()), null, true),
                ModCatalog.applyGrouping(mod("fabric-networking-api-v1", Set.of()), null, true),
                mod("true_core", Set.of(Badge.TRUE)));

        assertEquals(List.of("true_core"), ModQuery.DEFAULT.apply(mods).stream().map(ModInfo::id).toList());
    }
}
