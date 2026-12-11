package net.mavenmc.portals.client;

import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Client side of the portal colours (TP4b): the colour of the portal the local player stands in, for the portal
 * screen effect and the loading screen (reference: Colored Nether Portals; here without a network packet, because the
 * colour is part of the block state the client already knows).
 */
public final class ClientPortalColor {
    /** Colour of the last portal the player stood in; kept through the loading screen until the next portal. */
    private static PortalColor current = PortalColor.VANILLA;

    private ClientPortalColor() {
    }

    /** Looks at the blocks the player touches; only called while the portal screen effect is visible. */
    public static void update(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        AABB box = minecraft.player.getBoundingBox();
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockState state = minecraft.level.getBlockState(pos);
            if (state.getBlock() instanceof NetherPortalBlock) {
                current = PortalColors.colorOf(state);
                return;
            }
        }
    }

    public static PortalColor current() {
        return current;
    }

    /** The vanilla portal state in the current colour (its particle texture is the portal texture). */
    public static BlockState coloredPortal(BlockState vanilla) {
        return vanilla.hasProperty(PortalColors.COLOR) ? vanilla.setValue(PortalColors.COLOR, current) : vanilla;
    }

    public static TextureAtlasSprite sprite() {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet()
                .getParticleMaterial(coloredPortal(Blocks.NETHER_PORTAL.defaultBlockState())).sprite();
    }
}
