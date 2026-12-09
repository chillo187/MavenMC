package net.mavenmc.backpacks;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.ServerStatsCounter;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Design unlocks per player (rework R4, owner decision 2026-12-08), mostly read from the player's vanilla statistics,
 * so progress counts from the start of the world:
 * Leather – crafted backpacks; Bamboo – different pandas fed with bamboo ({@link PandaFeeding}, own attachment); Turtle Shell – crafted turtle shells; Diamond – mined
 * diamond ore (both kinds); Netherite – crafted or picked-up netherite ingots. Designs from Backpacked (2026-12-09):
 * Cardboard Box – logs mined; End Crystal – Ender Dragon killed; Rocket – blocks flown with elytra; the others count in
 * {@link DesignChallenges}; Vintage – most slots ever unlocked on one backpack (EIGENER VORSCHLAG: all 54).
 * Players in creative mode have all.
 */
public final class DesignUnlocks {
    private DesignUnlocks() {
    }

    /** Progress towards the design, capped at its target. */
    public static int progress(ServerPlayer player, BackpackDesign design) {
        return player.hasInfiniteMaterials() ? design.target() : earned(player, design);
    }

    /** Progress the player has really earned (creative mode not counted), capped at the target. */
    public static int earned(ServerPlayer player, BackpackDesign design) {
        ServerStatsCounter stats = player.getStats();
        int value = switch (design) {
            case LEATHER -> {
                int crafted = 0;
                for (BackpackDesign any : BackpackDesign.values()) {
                    crafted += stats.getValue(Stats.ITEM_CRAFTED.get(BackpackItems.get(any)));
                }
                yield crafted;
            }
            case BAMBOO -> PandaFeeding.fed(player);
            case TURTLE_SHELL -> stats.getValue(Stats.ITEM_CRAFTED.get(Items.TURTLE_HELMET));
            case DIAMOND -> stats.getValue(Stats.BLOCK_MINED.get(Blocks.DIAMOND_ORE))
                    + stats.getValue(Stats.BLOCK_MINED.get(Blocks.DEEPSLATE_DIAMOND_ORE));
            case NETHERITE -> stats.getValue(Stats.ITEM_CRAFTED.get(Items.NETHERITE_INGOT))
                    + stats.getValue(Stats.ITEM_PICKED_UP.get(Items.NETHERITE_INGOT));
            case VINTAGE -> DesignChallenges.get(player, DesignChallenges.SLOTS);
            case CARDBOARD_BOX -> {
                int logs = 0;
                for (var block : BuiltInRegistries.BLOCK.getTagOrEmpty(BlockTags.LOGS)) {
                    logs += stats.getValue(Stats.BLOCK_MINED.get(block.value()));
                }
                yield logs;
            }
            case SHEEP_PLUSH -> DesignChallenges.get(player, DesignChallenges.SHEAR);
            case HONEY_JAR -> DesignChallenges.get(player, DesignChallenges.HONEY);
            case TRASH_CAN -> DesignChallenges.get(player, DesignChallenges.COMPOST);
            case MINI_CHEST -> DesignChallenges.get(player, DesignChallenges.TREASURE);
            case WANDERING_BAG -> DesignChallenges.get(player, DesignChallenges.WANDERING);
            case PIGLIN_PACK -> DesignChallenges.get(player, DesignChallenges.PIGLIN);
            // The statistic counts centimetres; the challenge counts blocks.
            case ROCKET -> stats.getValue(Stats.CUSTOM.get(Stats.AVIATE_ONE_CM)) / 100;
            case END_CRYSTAL -> stats.getValue(Stats.ENTITY_KILLED.get(
                    BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("ender_dragon"))));
        };
        return Math.min(value, design.target());
    }

    public static boolean unlocked(ServerPlayer player, BackpackDesign design) {
        return progress(player, design) >= design.target();
    }
}
