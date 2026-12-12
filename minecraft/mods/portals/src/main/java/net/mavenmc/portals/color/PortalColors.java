package net.mavenmc.portals.color;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.mavenmc.portals.config.PortalsConfig;
import net.mavenmc.portals.link.FixedPortalLinks;
import net.mavenmc.portals.style.PortalStyles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.BlockUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Portal colours (TP4b). The colour is a block-state property of the nether portal block itself (and of the lying
 * portal, which extends it), like in Portals: Relinked – no extra block per colour, no block entity, no per-tick cost.
 *
 * <ul>
 *   <li>Right-click a portal with a dye: the whole portal takes that colour (one dye used up in survival, vanilla dye
 *       sound). Purple dye restores the vanilla portal.</li>
 *   <li>A portal that a journey creates at the destination gets the colour of the portal the traveller came from
 *       (reference: Colored Nether Portals).</li>
 * </ul>
 */
public final class PortalColors {
    public static final EnumProperty<PortalColor> COLOR = EnumProperty.create("portal_color", PortalColor.class);

    /** Recolouring changes the look only: no neighbour updates, like vanilla when it fills a portal. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Second dye click on a linked portal must come within 5 seconds. */
    static final long CONFIRM_TICKS = 100;
    private static final Map<UUID, Pending> PENDING = new HashMap<>();

    /** Colour of the portal the current traveller left from, while the destination is being prepared (server thread). */
    private static PortalColor travelling = PortalColor.VANILLA;

    private PortalColors() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register(PortalColors::useDye);
    }

    public static PortalColor colorOf(BlockState state) {
        return state.hasProperty(COLOR) ? state.getValue(COLOR) : PortalColor.VANILLA;
    }

    /** Right-click with a dye on a portal block. */
    public static InteractionResult useDye(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        DyeColor dye = stack.get(DataComponents.DYE);
        if (dye == null || player.isSpectator()) {
            return InteractionResult.PASS;
        }
        BlockPos pos = hit.getBlockPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof NetherPortalBlock)) {
            return InteractionResult.PASS;
        }
        PortalColor color = PortalColor.ofDye(dye.getSerializedName());
        if (colorOf(state) == color) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            if (FixedPortalLinks.isLinked(serverLevel, pos) && !confirmed(player, serverLevel, pos, color)) {
                player.sendOverlayMessage(Component.translatable("true_portals.color.unlink_warning"));
                return InteractionResult.SUCCESS;
            }
            recolorAndUnlink(serverLevel, pos, color);
            stack.consume(1, player);
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Recolouring by a player (dye or editor): a portal only leads to portals of its own colour, so its fixed link (and
     * every link into it) is removed first (owner decision 2026-12-12; the player was warned before).
     */
    public static int recolorAndUnlink(ServerLevel level, BlockPos pos, PortalColor color) {
        FixedPortalLinks.unlink(level, pos);
        return recolor(level, pos, color);
    }

    /**
     * The dye on a linked portal needs a second click within {@link #CONFIRM_TICKS} on the same portal with the same
     * colour; the first click only shows the warning.
     */
    private static boolean confirmed(Player player, ServerLevel level, BlockPos pos, PortalColor color) {
        long now = level.getGameTime();
        long portal = FixedPortalLinks.box(level, pos).map(box -> BlockPos.asLong(box.minX(), box.minY(), box.minZ())).orElse(pos.asLong());
        PENDING.values().removeIf(p -> now - p.time() > CONFIRM_TICKS);
        Pending before = PENDING.remove(player.getUUID());
        if (before != null && before.portal() == portal && before.color() == color) {
            return true;
        }
        PENDING.put(player.getUUID(), new Pending(portal, color, now));
        return false;
    }

    /** A dye click on a linked portal waiting for its confirmation. */
    private record Pending(long portal, PortalColor color, long time) {
    }

    /** Gives every connected block of the portal at {@code pos} the colour; returns how many blocks were changed. */
    public static int recolor(LevelAccessor level, BlockPos pos, PortalColor color) {
        BlockState start = level.getBlockState(pos);
        if (!start.hasProperty(COLOR)) {
            return 0;
        }
        Block block = start.getBlock();
        LongOpenHashSet seen = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        seen.add(pos.asLong());
        queue.enqueue(pos.asLong());
        int changed = 0;
        while (!queue.isEmpty()) {
            BlockPos current = BlockPos.of(queue.dequeueLong());
            BlockState state = level.getBlockState(current);
            if (state.getValue(COLOR) != color) {
                level.setBlock(current, state.setValue(COLOR, color), FLAGS);
                changed++;
            }
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (seen.size() < PortalsConfig.MAX_PORTAL_SIZE_LIMIT && seen.add(next.asLong()) && level.getBlockState(next).is(block)) {
                    queue.enqueue(next.asLong());
                }
            }
        }
        return changed;
    }

    /**
     * Colour for portal particles while a portal block spawns its own particles (client thread, set by the portal's
     * animateTick); {@code null} for every other portal particle.
     */
    public static PortalColor particleColor;

    /** Remembers the colour of the portal an entity is leaving through (called before the destination is prepared). */
    public static void startJourney(BlockState entryPortal) {
        travelling = colorOf(entryPortal);
        PortalStyles.startJourney(entryPortal);
    }

    public static PortalColor travelling() {
        return travelling;
    }

    public static void endJourney() {
        travelling = PortalColor.VANILLA;
        PortalStyles.endJourney();
    }

    /** A portal was just built at the destination: give it the traveller's colour. */
    public static void colorCreatedPortal(LevelAccessor level, Optional<BlockUtil.FoundRectangle> created) {
        if (travelling != PortalColor.VANILLA && created.isPresent()) {
            recolor(level, created.get().minCorner, travelling);
        }
        created.ifPresent(rectangle -> PortalStyles.styleCreatedPortal(level, rectangle.minCorner));
    }
}
