package net.mavenmc.portals.lying;

import java.util.Optional;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.color.PortalColors;
import net.mavenmc.portals.link.PortalBox;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.BlockUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;

/**
 * Where a lying portal leads (reference: Custom Nether Portals' portal teleporter): to the closest lying portal near the
 * scaled position, otherwise to the closest upright nether portal, otherwise a new vanilla portal is built there.
 * Search radii as in vanilla: 16 blocks in the nether, 128 in the overworld. Upright portals keep leading to upright
 * portals only, so vanilla's own exit logic never meets a lying portal.
 */
public final class LyingTravel {
    private LyingTravel() {
    }

    public static TeleportTransition destination(ServerLevel level, Entity entity) {
        ResourceKey<Level> targetKey = level.dimension() == Level.NETHER ? Level.OVERWORLD : Level.NETHER;
        ServerLevel target = level.getServer().getLevel(targetKey);
        if (target == null || !level.isAllowedToEnterPortal(target)) {
            return null;
        }
        boolean toNether = targetKey == Level.NETHER;
        double scale = toNether ? 0.125 : 8.0;
        WorldBorder border = target.getWorldBorder();
        BlockPos scaled = border.clampToBounds(entity.getX() * scale, entity.getY(), entity.getZ() * scale);
        int radius = toNether ? 16 : 128;

        PoiManager poi = target.getPoiManager();
        poi.ensureLoadedAndValid(target, scaled, radius);
        PortalColor color = PortalColors.travelling();
        Optional<BlockPos> lying = poi.findClosest(holder -> holder.is(LyingPortals.POI_KEY),
                        pos -> LyingPortals.is(target.getBlockState(pos)) && PortalColors.colorOf(target.getBlockState(pos)) == color,
                        scaled, radius, PoiManager.Occupancy.ANY);
        Vec3 arrival;
        BlockPos ticketPos;
        if (lying.isPresent()) {
            ticketPos = lying.get();
            arrival = besideLyingPortal(target, lying.get());
        } else {
            Optional<BlockPos> upright = target.getPortalForcer().findClosestPortalPosition(scaled, toNether, border);
            Optional<BlockUtil.FoundRectangle> created = upright.isPresent()
                    ? Optional.empty()
                    : target.getPortalForcer().createPortal(scaled, Direction.Axis.X);
            PortalColors.colorCreatedPortal(target, created);
            if (upright.isEmpty() && created.isEmpty()) {
                return null;
            }
            ticketPos = upright.orElseGet(() -> created.get().minCorner);
            arrival = insideUprightPortal(target, ticketPos);
        }
        TeleportTransition.PostTeleportTransition post = entity instanceof ServerPlayer
                ? TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET)
                : TeleportTransition.PLACE_PORTAL_TICKET;
        return new TeleportTransition(target, arrival, entity.getDeltaMovement(), entity.getYRot(), entity.getXRot(), post);
    }

    /** Standing on the bottom row of the upright portal, in its middle. */
    private static Vec3 insideUprightPortal(ServerLevel level, BlockPos portalBlock) {
        Optional<PortalBox> box = PortalBox.find((x, y, z) -> level.getBlockState(new BlockPos(x, y, z)).is(Blocks.NETHER_PORTAL),
                portalBlock.getX(), portalBlock.getY(), portalBlock.getZ());
        if (box.isEmpty()) {
            return Vec3.atBottomCenterOf(portalBlock);
        }
        PortalBox b = box.get();
        return new Vec3((b.minX() + b.maxX() + 1) / 2.0, b.minY(), (b.minZ() + b.maxZ() + 1) / 2.0);
    }

    /** Standing on the frame next to the lying portal (so nobody falls straight back in); above its middle if no spot is free. */
    private static Vec3 besideLyingPortal(ServerLevel level, BlockPos portalBlock) {
        Optional<PortalBox> box = PortalBox.find((x, y, z) -> LyingPortals.is(level.getBlockState(new BlockPos(x, y, z))),
                portalBlock.getX(), portalBlock.getY(), portalBlock.getZ());
        if (box.isEmpty()) {
            return Vec3.atBottomCenterOf(portalBlock.above());
        }
        PortalBox b = box.get();
        int y = b.minY();
        for (int x = b.minX() - 1; x <= b.maxX() + 1; x++) {
            for (int z = b.minZ() - 1; z <= b.maxZ() + 1; z++) {
                BlockPos ground = new BlockPos(x, y, z);
                BlockState state = level.getBlockState(ground);
                if (!state.isAir() && !LyingPortals.is(state) && level.getBlockState(ground.above()).isAir()
                        && level.getBlockState(ground.above(2)).isAir()) {
                    return Vec3.atBottomCenterOf(ground.above());
                }
            }
        }
        return new Vec3((b.minX() + b.maxX() + 1) / 2.0, y + 1, (b.minZ() + b.maxZ() + 1) / 2.0);
    }
}
