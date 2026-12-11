package net.mavenmc.essentials.building;

import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Fences, walls, panes and bars connecting to each other (package B3, as Better Walls). */
public final class Connections {
    private Connections() {
    }

    /** A fence also joins walls, all other fences (wood and nether brick) and panes or bars. */
    public static boolean fenceJoins(BlockState other) {
        return BuildRules.current().connectFences()
                && (other.getBlock() instanceof WallBlock || other.getBlock() instanceof FenceBlock || other.getBlock() instanceof IronBarsBlock);
    }

    /** A wall, a pane or bars also join fences. */
    public static boolean joinsFence(BlockState other) {
        return BuildRules.current().connectFences() && other.getBlock() instanceof FenceBlock;
    }
}
