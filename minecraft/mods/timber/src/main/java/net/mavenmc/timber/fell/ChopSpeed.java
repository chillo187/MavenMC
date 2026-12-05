package net.mavenmc.timber.fell;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.mavenmc.timber.TrueTimber;
import net.mavenmc.timber.command.TimberCommands;
import net.mavenmc.timber.config.TimberConfig;
import net.mavenmc.timber.tree.LevelTreeView;
import net.mavenmc.timber.tree.PlacedLogs;
import net.mavenmc.timber.tree.TreeScanner;
import net.mavenmc.timber.tree.TreeView;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

/**
 * "Bigger trees take longer" (owner request): chopping a tree takes as long as breaking every log of the
 * trunk at the chopped height – one log for a normal tree, four for a 2x2 trunk. Tool tier, Efficiency and
 * Haste still apply because only the vanilla break progress is divided.
 *
 * <p>Both sides compute the same value: the server from its config, the client from the rules the server
 * sent ({@link #setClientRules}); without True Timber on the server the client changes nothing.
 */
public final class ChopSpeed {
    /** Felling rules both sides need. */
    public record Rules(TimberConfig.FellingMode mode, TimberConfig.SneakMode sneakMode, boolean requireAxe,
                        boolean slowBigTrees, int maxLogs, boolean disabledForPlayer) {
    }

    private static final int MAX_CROSS_SECTION = 16;
    private static final long CACHE_MILLIS = 1000;
    private static final Map<Key, Cached> CACHE = new ConcurrentHashMap<>();
    private static volatile Rules clientRules;

    private record Key(boolean server, long pos) {
    }

    private record Cached(int divisor, long time) {
    }

    private ChopSpeed() {
    }

    /** Rules received from the server (client side); {@code null} when the server has no True Timber. */
    public static void setClientRules(Rules rules) {
        clientRules = rules;
        CACHE.clear();
    }

    /** Rules for the given player on the server. */
    public static Rules serverRules(ServerPlayer player) {
        TimberConfig config = TrueTimber.config();
        return new Rules(config.fellingMode(), config.sneakMode(), config.requireAxe(), config.slowBigTrees(),
                config.maxLogs(), !config.enabled() || TimberCommands.isDisabled(player));
    }

    /** Factor the vanilla break progress is divided by (1 = unchanged). */
    public static int divisor(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        boolean server = player instanceof ServerPlayer;
        Rules rules = player instanceof ServerPlayer serverPlayer ? serverRules(serverPlayer) : clientRules;
        if (rules == null || !rules.slowBigTrees() || rules.disabledForPlayer()
                || rules.mode() == TimberConfig.FellingMode.SHIFT_DOWN || !LevelTreeView.isLog(state)) {
            return 1;
        }
        if (rules.requireAxe() && !player.getMainHandItem().is(ItemTags.AXES)) {
            return 1;
        }
        boolean sneaking = player.isShiftKeyDown();
        boolean wholeTree = rules.sneakMode() == TimberConfig.SneakMode.SNEAK_FOR_SINGLE_LOG ? !sneaking : sneaking;
        if (!wholeTree) {
            return 1;
        }
        Key key = new Key(server, pos.asLong());
        long now = System.currentTimeMillis();
        Cached cached = CACHE.get(key);
        if (cached != null && now - cached.time() < CACHE_MILLIS) {
            return cached.divisor();
        }
        int divisor = compute(rules, player, level, pos);
        if (CACHE.size() > 64) {
            CACHE.clear();
        }
        CACHE.put(key, new Cached(divisor, now));
        return divisor;
    }

    private static int compute(Rules rules, Player player, BlockGetter level, BlockPos pos) {
        TreeView view;
        if (player instanceof ServerPlayer && level instanceof ServerLevel serverLevel) {
            boolean protect = TrueTimber.config().protectPlacedLogs();
            if (protect && PlacedLogs.contains(serverLevel, pos)) {
                return 1;
            }
            view = LevelTreeView.server(serverLevel, protect);
        } else {
            view = new LevelTreeView(level, p -> false);
        }
        if (new TreeScanner(rules.maxLogs()).scan(view, LevelTreeView.pos(pos)).isEmpty()) {
            return 1;
        }
        return TreeScanner.crossSection(view, LevelTreeView.pos(pos), MAX_CROSS_SECTION);
    }
}
