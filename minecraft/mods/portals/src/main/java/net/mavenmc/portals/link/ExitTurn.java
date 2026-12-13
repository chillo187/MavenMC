package net.mavenmc.portals.link;

import net.mavenmc.portals.lying.LyingPortals;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * View and motion when travelling between two upright portals that face different ways (owner bug report 2026-12-13:
 * the player came out facing the frame). Like vanilla's own portal travel, the view and the motion turn by 90° when the
 * axes differ, so the player keeps walking out of the opening. Lying portals keep the view.
 */
public final class ExitTurn {
    private ExitTurn() {
    }

    /** Whether travelling between these two portal blocks turns by a quarter (both upright, different axes). */
    public static boolean turns(BlockState from, BlockState to) {
        return from.getBlock() instanceof NetherPortalBlock && to.getBlock() instanceof NetherPortalBlock
                && !LyingPortals.is(from) && !LyingPortals.is(to)
                && from.hasProperty(NetherPortalBlock.AXIS) && to.hasProperty(NetherPortalBlock.AXIS)
                && from.getValue(NetherPortalBlock.AXIS) != to.getValue(NetherPortalBlock.AXIS);
    }

    /** The view direction at the exit. */
    public static float yaw(BlockState from, BlockState to, float yaw) {
        return turns(from, to) ? Mth.wrapDegrees(yaw + 90.0F) : yaw;
    }

    /** The motion at the exit (turned like the view). */
    public static Vec3 motion(BlockState from, BlockState to, Vec3 motion) {
        return turns(from, to) ? quarter(motion) : motion;
    }

    /** A direction or offset turned like the view at the exit (yaw + 90°). */
    public static Vec3 quarter(Vec3 v) {
        return new Vec3(-v.z, v.y, v.x);
    }
}
