package net.mavenmc.portals.frame;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Optional;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.frequency.Frequencies;
import net.mavenmc.portals.link.PortalBox;
import net.mavenmc.portals.lying.LyingPortals;
import net.mavenmc.portals.shape.FreeShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Editor-made portal frames (TP8d). In the game world only obsidian frames open portals; the editor can give an
 * existing portal another frame block (creative mode), and the designer builds new portals (TP8f). Such a portal is
 * remembered here so that it stays open while
 * its frame is closed in that block; a broken frame closes it like obsidian (owner decision C), and the entry is
 * dropped the next time the portal is looked up.
 */
public final class PortalFrames {
    /** Result of a frame change. */
    public enum Result { CHANGED, NOT_ALLOWED, NO_PORTAL }

    /** Frame blocks are replaced without neighbour shape updates, so the half-changed frame never closes the portal. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private PortalFrames() {
    }

    /** The frame block of the portal at this block: the editor-made one, else obsidian. */
    public static Block frameOf(ServerLevel level, BlockPos pos) {
        return entry(level, pos).map(PortalFrames::block).orElse(FreeShapes.FRAME);
    }

    /** Whether an editor-made portal at {@code pos} is still enclosed by its frame block (keeps it open). */
    public static boolean keepsOpen(LevelReader reader, BlockPos pos, BlockState portalState) {
        if (!(reader instanceof ServerLevel level)) {
            return false;
        }
        String dim = level.dimension().identifier().toString();
        PortalFrameData data = PortalFrameData.get(level.getServer());
        for (PortalFrame frame : data.frames()) {
            if (frame.dimension().equals(dim) && frame.box().contains(pos.getX(), pos.getY(), pos.getZ())) {
                Block block = block(frame);
                return LyingPortals.is(portalState)
                        ? FreeShapes.closedLying(level, pos, portalState, block)
                        : FreeShapes.closedFrame(level, pos, portalState, TruePortals.config().maxPortalSize(), block);
            }
        }
        return false;
    }

    /** Replaces the whole frame of the portal at {@code pos} with {@code block}; obsidian makes it a normal portal again. */
    public static Result change(ServerLevel level, BlockPos pos, Block block) {
        if (!FrameBlocks.allowed(block)) {
            return Result.NOT_ALLOWED;
        }
        Optional<PortalBox> box = Frequencies.box(level, pos);
        if (box.isEmpty()) {
            return Result.NO_PORTAL;
        }
        Block old = frameOf(level, pos);
        String dim = level.dimension().identifier().toString();
        PortalFrameData data = PortalFrameData.get(level.getServer());
        data.frames().removeIf(f -> f.dimension().equals(dim) && f.box().overlaps(box.get()));
        // Also obsidian is remembered: a designed arch or circle stays open even with free shapes switched off.
        data.frames().add(new PortalFrame(dim, box.get(), pos.asLong(), BuiltInRegistries.BLOCK.getKey(block).toString()));
        data.setDirty();
        if (block == old) {
            return Result.CHANGED;
        }
        BlockState portal = level.getBlockState(pos);
        boolean lying = LyingPortals.is(portal);
        boolean alongX = lying || portal.getValue(NetherPortalBlock.AXIS) == net.minecraft.core.Direction.Axis.X;
        BlockState replacement = block.defaultBlockState();
        LongOpenHashSet done = new LongOpenHashSet();
        PortalBox b = box.get();
        for (BlockPos inside : BlockPos.betweenClosed(b.minX(), b.minY(), b.minZ(), b.maxX(), b.maxY(), b.maxZ())) {
            if (!level.getBlockState(inside).is(portal.getBlock())) {
                continue;
            }
            // Every in-plane neighbour, corners included, that is part of the old frame.
            for (int du = -1; du <= 1; du++) {
                for (int dv = -1; dv <= 1; dv++) {
                    BlockPos next = lying ? inside.offset(du, 0, dv) : alongX ? inside.offset(du, dv, 0) : inside.offset(0, dv, du);
                    if (done.add(next.asLong()) && level.getBlockState(next).is(old)) {
                        level.setBlock(next, replacement, FLAGS);
                    }
                }
            }
        }
        return Result.CHANGED;
    }

    private static Optional<PortalFrame> entry(ServerLevel level, BlockPos pos) {
        String dim = level.dimension().identifier().toString();
        PortalFrameData data = PortalFrameData.get(level.getServer());
        for (PortalFrame frame : data.frames()) {
            if (frame.dimension().equals(dim) && frame.box().contains(pos.getX(), pos.getY(), pos.getZ())) {
                BlockPos anchor = BlockPos.of(frame.anchor());
                if (level.isLoaded(anchor) && !(level.getBlockState(anchor).getBlock() instanceof NetherPortalBlock)) {
                    // The portal was destroyed: its frame entry goes with it.
                    data.frames().remove(frame);
                    data.setDirty();
                    return Optional.empty();
                }
                return Optional.of(frame);
            }
        }
        return Optional.empty();
    }

    private static Block block(PortalFrame frame) {
        Block block = BuiltInRegistries.BLOCK.getValue(Identifier.parse(frame.block()));
        return block == Blocks.AIR ? FreeShapes.FRAME : block;
    }
}
