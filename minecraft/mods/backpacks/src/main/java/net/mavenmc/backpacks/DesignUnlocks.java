package net.mavenmc.backpacks;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Design unlocks per player (rework R4, owner decision 2026-12-08), read from the player's vanilla statistics, so no
 * own save data is needed and progress counts from the start of the world:
 * Leather – crafted backpacks; Bamboo – picked-up bamboo; Turtle Shell – crafted turtle shells; Diamond – mined
 * diamond ore (both kinds); Netherite – crafted or picked-up netherite ingots. Players in creative mode have all.
 */
public final class DesignUnlocks {
    private DesignUnlocks() {
    }

    /** Progress towards the design, capped at its target. */
    public static int progress(ServerPlayer player, BackpackDesign design) {
        if (player.hasInfiniteMaterials()) {
            return design.target();
        }
        ServerStatsCounter stats = player.getStats();
        int value = switch (design) {
            case LEATHER -> {
                int crafted = 0;
                for (BackpackDesign any : BackpackDesign.values()) {
                    crafted += stats.getValue(Stats.ITEM_CRAFTED.get(BackpackItems.get(any)));
                }
                yield crafted;
            }
            case BAMBOO -> stats.getValue(Stats.ITEM_PICKED_UP.get(Items.BAMBOO));
            case TURTLE_SHELL -> stats.getValue(Stats.ITEM_CRAFTED.get(Items.TURTLE_HELMET));
            case DIAMOND -> stats.getValue(Stats.BLOCK_MINED.get(Blocks.DIAMOND_ORE))
                    + stats.getValue(Stats.BLOCK_MINED.get(Blocks.DEEPSLATE_DIAMOND_ORE));
            case NETHERITE -> stats.getValue(Stats.ITEM_CRAFTED.get(Items.NETHERITE_INGOT))
                    + stats.getValue(Stats.ITEM_PICKED_UP.get(Items.NETHERITE_INGOT));
        };
        return Math.min(value, design.target());
    }

    public static boolean unlocked(ServerPlayer player, BackpackDesign design) {
        return progress(player, design) >= design.target();
    }
}
