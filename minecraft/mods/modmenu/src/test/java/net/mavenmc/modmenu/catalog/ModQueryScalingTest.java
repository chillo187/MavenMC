package net.mavenmc.modmenu.catalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Guards the cost of search/filter/sort for large mod lists (spec: mods screen < 100 ms with 200 mods).
 * The real screen open time is measured by the client game test.
 */
class ModQueryScalingTest {
    @Test
    void filteringTwoHundredModsIsFast() {
        List<ModInfo> mods = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            Set<Badge> badges = i % 5 == 0 ? Set.of(Badge.LIBRARY) : i % 7 == 0 ? Set.of(Badge.TRUE) : Set.of();
            mods.add(new ModInfo("mod_" + i, "Mod number " + i, "1.0." + i, "Description of mod " + i,
                    List.of("Author " + (i % 10)), badges, null, null));
        }
        ModQuery query = ModQuery.DEFAULT.withText("number 1");

        for (int i = 0; i < 50; i++) {
            query.apply(mods); // warm-up
        }
        long start = System.nanoTime();
        List<ModInfo> result = List.of();
        for (int i = 0; i < 100; i++) {
            result = query.apply(mods);
        }
        double perCallMs = (System.nanoTime() - start) / 100 / 1_000_000.0;

        assertEquals(111, result.size(), "mods 1, 10-19 and 100-199 match 'number 1'");
        assertTrue(perCallMs < 10, "one search over 200 mods took " + perCallMs + " ms");
    }
}
