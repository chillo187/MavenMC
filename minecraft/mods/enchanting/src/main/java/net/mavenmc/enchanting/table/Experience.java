package net.mavenmc.enchanting.table;

/**
 * Experience points of a player as vanilla counts them (pure maths, unit-tested). Rerolling costs points, not
 * levels (Easy Magic), so the cost hardly touches the levels saved up for enchanting.
 */
public final class Experience {
    private Experience() {
    }

    /** Points needed to go from {@code level} to {@code level + 1} (same formula as {@code Player.getXpNeededForNextLevel}). */
    public static int neededForNextLevel(int level) {
        if (level >= 30) {
            return 112 + (level - 30) * 9;
        }
        if (level >= 15) {
            return 37 + (level - 15) * 5;
        }
        return 7 + level * 2;
    }

    /** All points a player with this level and progress (0–1) has collected. */
    public static long totalPoints(int level, float progress) {
        long points = 0;
        for (int l = 0; l < level; l++) {
            points += neededForNextLevel(l);
        }
        return points + Math.round(progress * neededForNextLevel(level));
    }
}
