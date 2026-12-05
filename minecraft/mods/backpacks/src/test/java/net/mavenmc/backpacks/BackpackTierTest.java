package net.mavenmc.backpacks;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BackpackTierTest {
    @Test
    void slotsPerTierFollowTheOwnerDecision() {
        assertEquals(18, BackpackTier.LEATHER.slots());
        assertEquals(27, BackpackTier.BAMBOO.slots());
        assertEquals(36, BackpackTier.TURTLE_SHELL.slots());
        assertEquals(45, BackpackTier.DIAMOND.slots());
        assertEquals(54, BackpackTier.NETHERITE.slots());
    }

    @Test
    void everyTierAboveLeatherIsAnUpgradeOfThePreviousOne() {
        assertNull(BackpackTier.LEATHER.previous());
        assertNull(BackpackTier.LEATHER.upgradeMaterial());
        for (BackpackTier tier : BackpackTier.values()) {
            if (tier != BackpackTier.LEATHER) {
                assertEquals(BackpackTier.values()[tier.ordinal() - 1], tier.previous());
                assertTrue(tier.upgradeMaterial().startsWith("minecraft:"));
            }
        }
    }

    @Test
    void onlyNetheriteIsFireResistant() {
        for (BackpackTier tier : BackpackTier.values()) {
            assertEquals(tier == BackpackTier.NETHERITE, tier.fireResistant());
        }
    }
}
