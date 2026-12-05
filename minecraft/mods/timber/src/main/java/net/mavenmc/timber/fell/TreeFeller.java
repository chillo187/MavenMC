package net.mavenmc.timber.fell;

import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.mavenmc.timber.TrueTimber;
import net.mavenmc.timber.command.TimberCommands;
import net.mavenmc.timber.config.TimberConfig;
import net.mavenmc.timber.tree.LevelTreeView;
import net.mavenmc.timber.tree.PlacedLogs;
import net.mavenmc.timber.tree.Tree;
import net.mavenmc.timber.tree.TreeScanner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Server-side felling logic, hooked into Fabric's player block break events (no Mixin).
 *
 * <ul>
 *   <li>{@code INSTANT} and {@code FALL}: after the chopped log broke normally, the rest of the tree breaks.</li>
 *   <li>{@code SHIFT_DOWN}: the chop is replaced by removing the tree's top log; the tree sinks until the last
 *       log is chopped normally.</li>
 * </ul>
 */
public final class TreeFeller {
    private TreeFeller() {
    }

    public static void register() {
        PlayerBlockBreakEvents.BEFORE.register(TreeFeller::beforeBreak);
        PlayerBlockBreakEvents.AFTER.register(TreeFeller::afterBreak);
    }

    /**
     * Before the chop: (1) an axe too weak for the whole tree is blunted instead (owner decision 2026-12-02),
     * (2) shift-down mode replaces the chop by removing the top log. Returns {@code false} to cancel the break.
     */
    private static boolean beforeBreak(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        TimberConfig config = TrueTimber.config();
        if (!(level instanceof ServerLevel serverLevel)
                || !(player instanceof ServerPlayer serverPlayer)
                || !applies(config, serverLevel, serverPlayer, pos, state)) {
            return true;
        }
        boolean shiftDown = config.fellingMode() == TimberConfig.FellingMode.SHIFT_DOWN;
        long now = serverLevel.getGameTime();
        boolean known = shiftDown && ShiftingTrees.contains(serverLevel, pos, now);
        Optional<Tree> tree = scan(config, serverLevel, pos, !known);
        if (tree.isEmpty() || (shiftDown && tree.get().logs().isEmpty())) {
            return true;
        }
        ItemStack tool = serverPlayer.getMainHandItem();
        int cost = shiftDown || !config.damagePerLog() ? 1 : tree.get().logs().size() + 1;
        if (tooWeak(serverPlayer, tool, cost)) {
            bluntTool(serverLevel, serverPlayer, tool, tree.get().logs().size() + 1);
            return false;
        }
        if (!shiftDown) {
            return true;
        }
        BlockPos top = LevelTreeView.blockPos(tree.get().logs().getFirst());
        List<BlockPos> remaining = new java.util.ArrayList<>();
        remaining.add(pos);
        tree.get().logs().stream().skip(1).map(LevelTreeView::blockPos).forEach(remaining::add);
        ShiftingTrees.forget(serverLevel, top);
        ShiftingTrees.remember(serverLevel, remaining, now);
        BlockPos dropPos = config.dropsAtPlayer() ? serverPlayer.blockPosition() : pos;
        breakBlock(serverLevel, serverPlayer, top, dropPos, tool);
        damageTool(serverPlayer, tool, 1);
        return false;
    }

    /**
     * The axe does not have enough durability for the tree: it drops to 1 durability with the "tool broke"
     * sound, the tree stays, and the axe never breaks (at 1 durability this simply repeats).
     */
    private static void bluntTool(ServerLevel level, ServerPlayer player, ItemStack tool, int logs) {
        tool.setDamageValue(tool.getMaxDamage() - 1);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS,
                0.8F, 0.8F + level.getRandom().nextFloat() * 0.4F);
        player.sendOverlayMessage(Component.translatable("true_timber.message.tool_too_weak", logs));
    }

    private static void afterBreak(Level level, Player player, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)
                || !LevelTreeView.isLog(state)) {
            return;
        }
        TimberConfig config = TrueTimber.config();
        boolean applies = applies(config, serverLevel, serverPlayer, pos, state);
        PlacedLogs.remove(serverLevel, pos);
        boolean wasShifting = ShiftingTrees.contains(serverLevel, pos, serverLevel.getGameTime());
        ShiftingTrees.forget(serverLevel, pos);
        if (!applies) {
            return;
        }
        BlockPos dropPos = config.dropsAtPlayer() ? serverPlayer.blockPosition() : null;
        if (config.fellingMode() == TimberConfig.FellingMode.SHIFT_DOWN) {
            // The last log of a shift-down tree was chopped normally: replant, and clear the crown if left.
            if (wasShifting && config.replant()) {
                Replanter.schedule(serverLevel, state, List.of(pos));
            }
            Optional<Tree> crown = scan(config, serverLevel, pos);
            if (crown.isPresent() && crown.get().logs().isEmpty() && config.breakLeaves()) {
                breakLeaves(serverLevel, serverPlayer, crown.get(), dropPos);
            }
            return;
        }
        Optional<Tree> scanned = scan(config, serverLevel, pos);
        if (scanned.isEmpty()) {
            return;
        }
        Tree tree = scanned.get();
        List<BlockPos> trunkBase = new java.util.ArrayList<>();
        trunkBase.add(pos);
        tree.logs().stream().filter(log -> log.y() == pos.getY()).map(LevelTreeView::blockPos).forEach(trunkBase::add);

        ItemStack tool = serverPlayer.getMainHandItem();
        int cost = config.damagePerLog() ? tree.logs().size() : 0;
        if (cost > 0 && tooWeak(serverPlayer, tool, cost)) {
            return; // already handled before the chop; safety net only
        }
        if (config.fellingMode() == TimberConfig.FellingMode.FALL && startFall(config, serverLevel, serverPlayer, pos, tree, tool, dropPos)) {
            damageTool(serverPlayer, tool, cost);
            if (config.replant()) {
                Replanter.schedule(serverLevel, state, trunkBase);
            }
            return;
        }
        for (Tree.Pos log : tree.logs()) {
            BlockPos logPos = LevelTreeView.blockPos(log);
            breakBlock(serverLevel, serverPlayer, logPos, dropPos == null ? logPos : dropPos, tool);
        }
        if (config.breakLeaves()) {
            breakLeaves(serverLevel, serverPlayer, tree, dropPos);
        }
        damageTool(serverPlayer, tool, cost);
        if (config.replant()) {
            Replanter.schedule(serverLevel, state, trunkBase);
        }
    }

    /**
     * Starts the falling animation (spec T8). Returns {@code false} if the limits do not allow it; the caller
     * then breaks the tree instantly.
     */
    private static boolean startFall(TimberConfig config, ServerLevel level, ServerPlayer player, BlockPos base, Tree tree,
                                     ItemStack tool, BlockPos dropPos) {
        List<Tree.Pos> leaves = config.breakLeaves() ? tree.leaves() : List.of();
        if (!FallingTrees.canStart(tree.logs().size() + leaves.size())) {
            return false;
        }
        Direction direction = fallDirection(level, player, base, tree.logs().size() + 1);
        FallingTree falling = new FallingTree(level, base, direction.getStepX(), direction.getStepZ(), dropPos);
        boolean creative = player.isCreative();
        // Logs first (from the bottom), then leaves: removing logs never drops leaves early.
        for (Tree.Pos log : tree.logs().reversed()) {
            BlockPos pos = LevelTreeView.blockPos(log);
            BlockState state = level.getBlockState(pos);
            List<ItemStack> drops = creative ? List.of() : Block.getDrops(state, level, pos, level.getBlockEntity(pos), player, tool);
            falling.add(pos, state, drops);
            PlacedLogs.remove(level, pos);
        }
        for (Tree.Pos leaf : leaves) {
            BlockPos pos = LevelTreeView.blockPos(leaf);
            BlockState state = level.getBlockState(pos);
            falling.add(pos, state, creative ? List.of() : Block.getDrops(state, level, pos, null));
        }
        FallingTrees.start(falling);
        return true;
    }

    /**
     * The tree falls away from the player; if that side is blocked, towards the side with the most free space.
     */
    private static Direction fallDirection(ServerLevel level, ServerPlayer player, BlockPos base, int height) {
        Direction facing = player.getDirection();
        List<Direction> candidates = List.of(facing, facing.getClockWise(), facing.getCounterClockWise(), facing.getOpposite());
        Direction best = facing;
        int bestFree = -1;
        for (Direction candidate : candidates) {
            int free = 0;
            for (int step = 1; step <= height; step++) {
                BlockPos check = base.above().relative(candidate, step);
                if (level.getBlockState(check).canBeReplaced()) {
                    free++;
                }
            }
            if (candidate == facing && free * 10 >= height * 6) {
                return facing;
            }
            if (free > bestFree) {
                best = candidate;
                bestFree = free;
            }
        }
        return best;
    }

    /** Whether the chop should fell the tree: log, tool, sneaking and protection rules. */
    private static boolean applies(TimberConfig config, ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state) {
        if (!config.enabled() || !LevelTreeView.isLog(state) || TimberCommands.isDisabled(player)) {
            return false;
        }
        if (config.requireAxe() && !player.getMainHandItem().is(ItemTags.AXES)) {
            return false;
        }
        boolean sneaking = player.isShiftKeyDown();
        boolean wholeTree = config.sneakMode() == TimberConfig.SneakMode.SNEAK_FOR_SINGLE_LOG ? !sneaking : sneaking;
        if (!wholeTree) {
            return false;
        }
        return !(config.protectPlacedLogs() && PlacedLogs.contains(level, pos));
    }

    private static Optional<Tree> scan(TimberConfig config, ServerLevel level, BlockPos pos) {
        return scan(config, level, pos, true);
    }

    private static Optional<Tree> scan(TimberConfig config, ServerLevel level, BlockPos pos, boolean requireLeaves) {
        return new TreeScanner(config.maxLogs())
                .scan(LevelTreeView.server(level, config.protectPlacedLogs()), LevelTreeView.pos(pos), requireLeaves);
    }

    /** Breaks a block with effects; drops (with the tool's enchantments) appear at {@code dropPos}. */
    private static void breakBlock(ServerLevel level, ServerPlayer player, BlockPos pos, BlockPos dropPos, ItemStack tool) {
        BlockState state = level.getBlockState(pos);
        BlockEntity blockEntity = level.getBlockEntity(pos);
        level.destroyBlock(pos, false, player, 512);
        if (!player.isCreative()) {
            Block.dropResources(state, level, dropPos, blockEntity, player, tool);
        }
        PlacedLogs.remove(level, pos);
    }

    /** Breaks the tree's leaves quietly; normal leaf drops (saplings, sticks, apples). */
    private static void breakLeaves(ServerLevel level, ServerPlayer player, Tree tree, BlockPos dropPos) {
        for (Tree.Pos leaf : tree.leaves()) {
            BlockPos leafPos = LevelTreeView.blockPos(leaf);
            BlockState state = level.getBlockState(leafPos);
            level.removeBlock(leafPos, false);
            if (!player.isCreative()) {
                Block.dropResources(state, level, dropPos == null ? leafPos : dropPos);
            }
        }
    }

    /** Whether the tool would break (or reach 0) paying {@code damage}; creative and unbreakable tools never are. */
    private static boolean tooWeak(ServerPlayer player, ItemStack tool, int damage) {
        return !noToolWear(player) && tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= damage;
    }

    /** Same rule vanilla uses for tool wear: players with creative abilities wear no tools. */
    private static boolean noToolWear(ServerPlayer player) {
        return player.getAbilities().instabuild;
    }

    /** Unbreaking is applied by vanilla inside {@code hurtAndBreak}. */
    private static void damageTool(ServerPlayer player, ItemStack tool, int damage) {
        if (damage > 0 && !noToolWear(player) && tool.isDamageableItem()) {
            tool.hurtAndBreak(damage, player, EquipmentSlot.MAINHAND);
        }
    }
}
