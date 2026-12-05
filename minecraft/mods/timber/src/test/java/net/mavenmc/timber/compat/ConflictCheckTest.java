package net.mavenmc.timber.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ConflictCheckTest {
    @Test
    void findsKnownTreeFellingMods() {
        Set<String> loaded = Set.of("fabric-api", "fallingtree", "treechop", "true_timber");

        assertEquals(List.of("FallingTree", "HT's TreeChop"), ConflictCheck.find(loaded::contains));
        assertEquals(List.of(), ConflictCheck.find(Set.of("fabric-api")::contains));
    }
}
