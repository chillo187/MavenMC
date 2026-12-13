package net.mavenmc.enchanting.table;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LevelChoiceTest {
    @Test
    void chosenShelvesStayInRange() {
        assertEquals(0, LevelChoice.clamp(-3, 15));
        assertEquals(7, LevelChoice.clamp(7, 15));
        assertEquals(6, LevelChoice.clamp(9, 6));
        assertEquals(15, LevelChoice.clamp(40, 32));
        assertEquals(0, LevelChoice.clamp(5, 0));
    }
}
