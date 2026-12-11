package net.mavenmc.portals.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.link.FixedLink;
import net.mavenmc.portals.link.FixedPortalLinks;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Admin commands for fixed links (TP2), operators only:
 * <ul>
 *   <li>{@code /trueportals link [pos]} – shows where the portal you look at (or at {@code pos}) is linked to;</li>
 *   <li>{@code /trueportals unlink [pos]} – removes its link and every link that leads into it.</li>
 * </ul>
 * Texts carry an English fallback, so players without the mod read them too.
 */
public final class TruePortalsCommands {
    /** How far a player may look at a portal. */
    private static final double REACH = 8.0;

    private TruePortalsCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("trueportals")
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("link")
                        .executes(context -> show(context.getSource(), lookedAt(context.getSource())))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(context -> show(context.getSource(), at(context)))))
                .then(Commands.literal("unlink")
                        .executes(context -> unlink(context.getSource(), lookedAt(context.getSource())))
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(context -> unlink(context.getSource(), at(context))))));
    }

    private static Optional<BlockPos> at(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        return Optional.of(BlockPosArgument.getLoadedBlockPos(context, "pos"));
    }

    /** The block the player looks at (portal blocks are hit by their outline), if any. */
    private static Optional<BlockPos> lookedAt(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            return Optional.empty();
        }
        HitResult hit = player.pick(REACH, 1.0F, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            return Optional.of(blockHit.getBlockPos());
        }
        return Optional.empty();
    }

    private static int show(CommandSourceStack source, Optional<BlockPos> pos) {
        ServerLevel level = source.getLevel();
        if (pos.isEmpty() || !level.getBlockState(pos.get()).is(Blocks.NETHER_PORTAL)) {
            source.sendFailure(text("not_a_portal", "No nether portal there."));
            return 0;
        }
        Optional<FixedLink> link = FixedPortalLinks.linkOf(level, pos.get());
        if (link.isEmpty()) {
            source.sendSuccess(() -> text("no_link", "This portal has no fixed link."), false);
        } else {
            BlockPos target = BlockPos.of(link.get().targetPos());
            String where = target.getX() + " " + target.getY() + " " + target.getZ();
            boolean works = FixedPortalLinks.works(source.getServer(), link.get());
            source.sendSuccess(() -> works
                    ? text("link", "This portal is linked to %s at %s.", link.get().targetDimension(), where)
                    : text("link_broken", "This portal was linked to %s at %s, but that portal is gone. The link is removed on the next trip.",
                            link.get().targetDimension(), where), false);
        }
        noteIfOff(source);
        return 1;
    }

    private static int unlink(CommandSourceStack source, Optional<BlockPos> pos) {
        ServerLevel level = source.getLevel();
        if (pos.isEmpty() || !level.getBlockState(pos.get()).is(Blocks.NETHER_PORTAL)) {
            source.sendFailure(text("not_a_portal", "No nether portal there."));
            return 0;
        }
        int removed = FixedPortalLinks.unlink(level, pos.get());
        source.sendSuccess(() -> text("unlinked", "Link removed (%s entries). The next trip links the portal again if fixed links are on.",
                removed), true);
        noteIfOff(source);
        return Math.max(1, removed);
    }

    private static void noteIfOff(CommandSourceStack source) {
        if (!TruePortals.config().fixedLinks()) {
            source.sendSuccess(() -> text("fixed_links_off", "Note: fixed links are switched off in the settings."), false);
        }
    }

    private static Component text(String key, String fallback, Object... args) {
        return Component.translatableWithFallback(TruePortals.MOD_ID + ".command." + key, fallback, args);
    }
}
