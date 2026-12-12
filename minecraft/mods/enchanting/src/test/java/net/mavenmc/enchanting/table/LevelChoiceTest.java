package net.mavenmc.enchanting.table;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LevelChoiceTest {
    @Test
    void maximumFollowsVanillasThirdRow() {
        assertEquals(8, LevelChoice.maxLevel(0));
        assertEquals(9, LevelChoice.maxLevel(1));
        assertEquals(30, LevelChoice.maxLevel(15));
        assertEquals(30, LevelChoice.maxLevel(40));
    }

    @Test
    void chosenLevelsStayInRange() {
        assertEquals(3, LevelChoice.clamp(1, 30));
        assertEquals(17, LevelChoice.clamp(17, 30));
        assertEquals(8, LevelChoice.clamp(50, 8));
    }
}
