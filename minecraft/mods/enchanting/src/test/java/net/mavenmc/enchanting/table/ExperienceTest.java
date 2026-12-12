package net.mavenmc.enchanting.table;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ExperienceTest {
    @Test
    void neededPointsFollowTheVanillaCurve() {
        assertEquals(7, Experience.neededForNextLevel(0));
        assertEquals(35, Experience.neededForNextLevel(14));
        assertEquals(37, Experience.neededForNextLevel(15));
        assertEquals(112, Experience.neededForNextLevel(30));
    }

    @Test
    void totalPointsMatchTheMinecraftWiki() {
        // Known totals: level 16 = 352 points, level 30 = 1395 points.
        assertEquals(352, Experience.totalPoints(16, 0f));
        assertEquals(1395, Experience.totalPoints(30, 0f));
        assertEquals(0, Experience.totalPoints(0, 0f));
        assertEquals(4, Experience.totalPoints(0, 0.5f));
    }
}
