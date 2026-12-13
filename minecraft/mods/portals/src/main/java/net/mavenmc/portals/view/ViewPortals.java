package net.mavenmc.portals.view;

import net.mavenmc.portals.link.PortalBox;
import net.mavenmc.portals.lying.LyingPortals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Portal view: what the two portals of a link look like in the world (shared by server and client). */
public final class ViewPortals {
    private ViewPortals() {
    }

    public static AABB aabb(PortalBox b) {
        return new AABB(b.minX(), b.minY(), b.minZ(), b.maxX() + 1, b.maxY() + 1, b.maxZ() + 1);
    }

    public static boolean inside(PortalBox b, BlockPos pos) {
        return pos.getX() >= b.minX() && pos.getX() <= b.maxX() && pos.getY() >= b.minY() && pos.getY() <= b.maxY()
                && pos.getZ() >= b.minZ() && pos.getZ() <= b.maxZ();
    }

    /** A portal block of the box (free shapes do not fill it), or null when that part of the world is not loaded here. */
    public static BlockState state(Level level, PortalBox b) {
        if (level == null) {
            return null;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = b.minY(); y <= b.maxY(); y++) {
            for (int x = b.minX(); x <= b.maxX(); x++) {
                for (int z = b.minZ(); z <= b.maxZ(); z++) {
                    if (!level.isLoaded(pos.set(x, y, z))) {
                        return null;
                    }
                    BlockState state = level.getBlockState(pos);
                    if (state.getBlock() instanceof NetherPortalBlock) {
                        return state;
                    }
                }
            }
        }
        return null;
    }

    /** The direction a portal's surface faces (unsigned): from its block, else from the shape of its box. */
    public static Vec3 normal(BlockState state, PortalBox b) {
        if (state != null) {
            if (LyingPortals.is(state)) {
                return new Vec3(0, 1, 0);
            }
            if (state.hasProperty(NetherPortalBlock.AXIS)) {
                return state.getValue(NetherPortalBlock.AXIS) == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
            }
        }
        if (b.minY() == b.maxY() && b.minX() != b.maxX() && b.minZ() != b.maxZ()) {
            return new Vec3(0, 1, 0);
        }
        return b.minZ() == b.maxZ() ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
    }

    /** Whether the block is an upright nether portal block (seamless passage is for upright portals only). */
    public static boolean upright(BlockState state) {
        return state != null && state.getBlock() instanceof NetherPortalBlock && !LyingPortals.is(state)
                && state.hasProperty(NetherPortalBlock.AXIS);
    }
}
