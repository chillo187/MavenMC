package net.mavenmc.timber.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.timber.fell.ChopSpeed;
import net.mavenmc.timber.fell.Replanter;
import net.mavenmc.timber.tree.LevelTreeView;
import net.mavenmc.timber.tree.PlacedLogs;
import net.mavenmc.timber.tree.TreeScanner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;

/**
 * Server game tests for True Timber (default settings: instant felling, sneaking chops one log, axe
 * required, placed logs protected). Trees are built by the test; leaves get their vanilla distances during
 * a short delay before chopping.
 */
public final class TrueTimberGameTest {
    private static final int TRUNK_X = 3;
    private static final int TRUNK_Z = 3;
    private static final int HEIGHT = 4;

    /** Oak-like tree: trunk at (3, 1..4, 3), natural leaves around the top. */
    private static void buildTree(GameTestHelper helper) {
        for (int y = 1; y <= HEIGHT; y++) {
            helper.setBlock(TRUNK_X, y, TRUNK_Z, Blocks.OAK_LOG);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int y = HEIGHT - 1; y <= HEIGHT + 1; y++) {
                    if (helper.getBlockState(new BlockPos(TRUNK_X + dx, y, TRUNK_Z + dz)).isAir()) {
                        helper.setBlock(TRUNK_X + dx, y, TRUNK_Z + dz,
                                Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false));
                    }
                }
            }
        }
    }

    private static ServerPlayer lumberjack(GameTestHelper helper, boolean sneaking) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        player.setShiftKeyDown(sneaking);
        return player;
    }

    private static void chop(GameTestHelper helper, ServerPlayer player, int y) {
        player.gameMode.destroyBlock(helper.absolutePos(new BlockPos(TRUNK_X, y, TRUNK_Z)));
    }

    @GameTest
    public void instantFellingRemovesTheWholeTree(GameTestHelper helper) {
        buildTree(helper);
        helper.runAfterDelay(5, () -> {
            chop(helper, lumberjack(helper, false), 1);
            for (int y = 1; y <= HEIGHT; y++) {
                helper.assertBlockNotPresent(Blocks.OAK_LOG, TRUNK_X, y, TRUNK_Z);
            }
            helper.assertBlockNotPresent(Blocks.OAK_LEAVES, TRUNK_X + 1, HEIGHT, TRUNK_Z);
            helper.succeed();
        });
    }

    @GameTest
    public void sneakingChopsOnlyOneLog(GameTestHelper helper) {
        buildTree(helper);
        helper.runAfterDelay(5, () -> {
            chop(helper, lumberjack(helper, true), 1);
            helper.assertBlockNotPresent(Blocks.OAK_LOG, TRUNK_X, 1, TRUNK_Z);
            helper.assertBlockPresent(Blocks.OAK_LOG, TRUNK_X, 2, TRUNK_Z);
            helper.succeed();
        });
    }

    @GameTest
    public void placedLogsAreNeverFelled(GameTestHelper helper) {
        buildTree(helper);
        PlacedLogs.add(helper.getLevel(), helper.absolutePos(new BlockPos(TRUNK_X, 2, TRUNK_Z)));
        helper.runAfterDelay(5, () -> {
            chop(helper, lumberjack(helper, false), 1);
            helper.assertBlockPresent(Blocks.OAK_LOG, TRUNK_X, 2, TRUNK_Z);
            helper.assertBlockPresent(Blocks.OAK_LOG, TRUNK_X, 3, TRUNK_Z);
            helper.succeed();
        });
    }

    @GameTest
    public void logsWithoutLeavesAreNotATree(GameTestHelper helper) {
        for (int y = 1; y <= HEIGHT; y++) {
            helper.setBlock(TRUNK_X, y, TRUNK_Z, Blocks.OAK_LOG);
        }
        chop(helper, lumberjack(helper, false), 1);
        helper.assertBlockPresent(Blocks.OAK_LOG, TRUNK_X, 2, TRUNK_Z);
        helper.succeed();
    }

    /** Grows saplings with bone meal; returns false if the tree did not grow within 64 tries. */
    private static boolean grow(GameTestHelper helper, BlockPos sapling) {
        BlockPos absolute = helper.absolutePos(sapling);
        for (int i = 0; i < 64 && !helper.getLevel().getBlockState(absolute).is(BlockTags.LOGS); i++) {
            BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), helper.getLevel(), absolute);
        }
        return helper.getLevel().getBlockState(absolute).is(BlockTags.LOGS);
    }

    private static int logsLeft(GameTestHelper helper) {
        int count = 0;
        for (int x = -2; x <= 9; x++) {
            for (int z = -2; z <= 9; z++) {
                for (int y = 1; y <= 30; y++) {
                    if (helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(x, y, z))).is(BlockTags.LOGS)) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    /** Trees grown from saplings are felled right away (owner report 2026-12-02). */
    @GameTest
    public void saplingGrownOakIsFelled(GameTestHelper helper) {
        helper.setBlock(TRUNK_X, 1, TRUNK_Z, Blocks.DIRT);
        helper.setBlock(TRUNK_X, 2, TRUNK_Z, Blocks.OAK_SAPLING);
        if (!grow(helper, new BlockPos(TRUNK_X, 2, TRUNK_Z))) {
            throw new AssertionError("test setup: oak did not grow");
        }
        chop(helper, lumberjack(helper, false), 2);
        if (logsLeft(helper) != 0) {
            throw new AssertionError(logsLeft(helper) + " logs left after felling a grown oak");
        }
        helper.succeed();
    }

    /** A 2x2 giant tree (trunk built by the test, natural crown) is felled completely from one base log. */
    @GameTest
    public void twoByTwoTreeIsFelled(GameTestHelper helper) {
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                for (int y = 1; y <= 5; y++) {
                    helper.setBlock(TRUNK_X + dx, y, TRUNK_Z + dz, Blocks.DARK_OAK_LOG);
                }
            }
        }
        for (int dx = -2; dx <= 3; dx++) {
            for (int dz = -2; dz <= 3; dz++) {
                for (int y = 5; y <= 6; y++) {
                    if (helper.getBlockState(new BlockPos(TRUNK_X + dx, y, TRUNK_Z + dz)).isAir()) {
                        helper.setBlock(TRUNK_X + dx, y, TRUNK_Z + dz,
                                Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false));
                    }
                }
            }
        }
        helper.runAfterDelay(5, () -> {
            chop(helper, lumberjack(helper, false), 1);
            if (logsLeft(helper) != 0) {
                throw new AssertionError(logsLeft(helper) + " logs left after felling a 2x2 tree");
            }
            helper.succeed();
        });
    }

    /** Replanting (setting, default off): an oak sapling is planted where the oak trunk stood. */
    @GameTest
    public void replanterPlantsMatchingSapling(GameTestHelper helper) {
        helper.setBlock(TRUNK_X, 0, TRUNK_Z, Blocks.DIRT);
        BlockPos base = helper.absolutePos(new BlockPos(TRUNK_X, 1, TRUNK_Z));
        Replanter.plantNow(helper.getLevel(), Blocks.OAK_LOG.defaultBlockState(), java.util.List.of(base));
        helper.assertBlockPresent(Blocks.OAK_SAPLING, TRUNK_X, 1, TRUNK_Z);
        helper.succeed();
    }

    /** Bigger trees take longer: a 2x2 trunk needs four times the normal chopping time, a 1x1 trunk the normal time. */
    @GameTest
    public void twoByTwoTrunkTakesFourTimesAsLong(GameTestHelper helper) {
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                for (int y = 1; y <= 4; y++) {
                    helper.setBlock(TRUNK_X + dx, y, TRUNK_Z + dz, Blocks.SPRUCE_LOG);
                }
            }
        }
        helper.setBlock(1, 1, 1, Blocks.SPRUCE_LOG);
        for (int dx = -2; dx <= 3; dx++) {
            for (int dz = -2; dz <= 3; dz++) {
                if (helper.getBlockState(new BlockPos(TRUNK_X + dx, 5, TRUNK_Z + dz)).isAir()) {
                    helper.setBlock(TRUNK_X + dx, 5, TRUNK_Z + dz,
                            Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false));
                }
            }
        }
        helper.runAfterDelay(5, () -> {
            ServerPlayer player = lumberjack(helper, false);
            BlockPos base = helper.absolutePos(new BlockPos(TRUNK_X, 1, TRUNK_Z));
            int divisor = ChopSpeed.divisor(helper.getLevel().getBlockState(base), player, helper.getLevel(), base);
            if (divisor != 4) {
                throw new AssertionError("2x2 trunk: expected 4x chopping time, got " + divisor);
            }
            BlockPos post = helper.absolutePos(new BlockPos(1, 1, 1));
            if (ChopSpeed.divisor(helper.getLevel().getBlockState(post), player, helper.getLevel(), post) != 1) {
                throw new AssertionError("a lone log without crown must keep the normal chopping time");
            }
            helper.succeed();
        });
    }

    /** An axe without enough durability is blunted to 1 and the tree stays (owner decision 2026-12-02). */
    @GameTest
    public void tooWeakAxeIsBluntedAndTreeStays(GameTestHelper helper) {
        buildTree(helper);
        helper.runAfterDelay(5, () -> {
            ServerPlayer player = lumberjack(helper, false);
            player.setGameMode(GameType.SURVIVAL); // mock players start with creative abilities (no tool wear)
            ItemStack axe = player.getMainHandItem();
            axe.setDamageValue(axe.getMaxDamage() - 3); // 3 durability left, the tree has 4 logs
            chop(helper, player, 1);
            if (axe.getMaxDamage() - axe.getDamageValue() != 1 || player.getMainHandItem().isEmpty()) {
                throw new AssertionError("axe must be left at 1 durability, not broken; left: "
                        + (axe.getMaxDamage() - axe.getDamageValue()));
            }
            for (int y = 1; y <= HEIGHT; y++) {
                helper.assertBlockPresent(Blocks.OAK_LOG, TRUNK_X, y, TRUNK_Z);
            }
            chop(helper, player, 1); // repeats at 1 durability, never breaks
            if (player.getMainHandItem().isEmpty()) {
                throw new AssertionError("axe broke at 1 durability");
            }
            helper.assertBlockPresent(Blocks.OAK_LOG, TRUNK_X, 1, TRUNK_Z);
            helper.succeed();
        });
    }

    /**
     * Performance check (package 2.11): scan and fell a big 2x2 tree (100 logs + crown) on the server thread.
     * Results are logged with "[benchmark]"; generous guards catch regressions on shared CI machines.
     */
    @GameTest
    public void bigTreeBenchmark(GameTestHelper helper) {
        int height = 25;
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                for (int y = 1; y <= height; y++) {
                    helper.setBlock(TRUNK_X + dx, y, TRUNK_Z + dz, Blocks.SPRUCE_LOG);
                }
            }
        }
        for (int dx = -2; dx <= 3; dx++) {
            for (int dz = -2; dz <= 3; dz++) {
                for (int y = height - 2; y <= height + 1; y++) {
                    if (helper.getBlockState(new BlockPos(TRUNK_X + dx, y, TRUNK_Z + dz)).isAir()) {
                        helper.setBlock(TRUNK_X + dx, y, TRUNK_Z + dz,
                                Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, false));
                    }
                }
            }
        }
        helper.runAfterDelay(5, () -> {
            BlockPos base = helper.absolutePos(new BlockPos(TRUNK_X, 1, TRUNK_Z));
            TreeScanner scanner = new TreeScanner(256);
            LevelTreeView view = LevelTreeView.server(helper.getLevel(), true);
            long[] scans = new long[21];
            int logs = 0;
            for (int i = 0; i < scans.length; i++) {
                long start = System.nanoTime();
                logs = scanner.scan(view, LevelTreeView.pos(base)).orElseThrow().logs().size() + 1;
                scans[i] = System.nanoTime() - start;
            }
            java.util.Arrays.sort(scans);
            double scanMs = scans[scans.length / 2] / 1_000_000.0;

            ServerPlayer player = lumberjack(helper, false);
            long start = System.nanoTime();
            player.gameMode.destroyBlock(base);
            double fellMs = (System.nanoTime() - start) / 1_000_000.0;

            net.mavenmc.timber.TrueTimber.LOGGER.info(
                    "[benchmark] True Timber: tree with {} logs - scan median {} ms, full instant felling {} ms",
                    logs, String.format(java.util.Locale.ROOT, "%.3f", scanMs), String.format(java.util.Locale.ROOT, "%.2f", fellMs));
            if (logs != 4 * height) {
                throw new AssertionError("expected " + 4 * height + " logs, scanned " + logs);
            }
            if (scanMs > 20 || fellMs > 250) {
                throw new AssertionError("too slow: scan " + scanMs + " ms, felling " + fellMs + " ms");
            }
            if (logsLeft(helper) != 0) {
                throw new AssertionError("big tree not felled completely");
            }
            helper.succeed();
        });
    }

    @GameTest
    public void placingALogByHandRecordsIt(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        BlockPos clicked = new BlockPos(1, 1, 1);
        helper.setBlock(clicked, Blocks.STONE);
        helper.placeAt(player, new ItemStack(Items.OAK_LOG), clicked, Direction.UP);
        BlockPos placed = helper.absolutePos(clicked.above());
        if (!helper.getLevel().getBlockState(placed).is(Blocks.OAK_LOG)) {
            throw new AssertionError("test setup: log was not placed above the clicked block");
        }
        if (!PlacedLogs.contains(helper.getLevel(), placed)) {
            throw new AssertionError("placed log was not recorded");
        }
        helper.succeed();
    }
}
