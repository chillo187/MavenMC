package net.mavenmc.portals.link;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Fixed links (TP2): once something travelled between two nether portals, both stay linked for everything that goes
 * through them, even if another portal is built closer. A portal that already has a working link keeps it (first link
 * wins), so a new portal nearby never steals the way back of an existing pair. A link whose target portal is gone is
 * removed on the next trip and replaced by the next successful one.
 */
public final class FixedPortalLinks {
    private FixedPortalLinks() {
    }

    /** The linked target portal for something stepping in at {@code entry} in {@code from} and travelling into {@code target}. */
    public static Optional<BlockPos> target(MinecraftServer server, ResourceKey<Level> from, BlockPos entry, ServerLevel target) {
        FixedLinkData data = FixedLinkData.get(server);
        Optional<FixedLink> link = data.links().find(key(from), entry.getX(), entry.getY(), entry.getZ());
        if (link.isEmpty() || !link.get().targetDimension().equals(key(target.dimension()))) {
            return Optional.empty();
        }
        BlockPos pos = BlockPos.of(link.get().targetPos());
        if (isPortal(target, pos)) {
            return Optional.of(pos);
        }
        data.links().remove(link.get());
        data.setDirty();
        return Optional.empty();
    }

    /** After a trip from the portal at {@code originBlock} to the one at {@code arrivalBlock}: links each portal that has no working link yet. */
    public static void linkIfFree(ServerLevel origin, BlockPos originBlock, ServerLevel destination, BlockPos arrivalBlock) {
        Optional<PortalBox> originBox = box(origin, originBlock);
        Optional<PortalBox> arrivalBox = box(destination, arrivalBlock);
        if (originBox.isEmpty() || arrivalBox.isEmpty()) {
            return;
        }
        FixedLinkData data = FixedLinkData.get(origin.getServer());
        boolean changed = false;
        if (!hasWorkingLink(origin.getServer(), data, origin, originBox.get())) {
            data.links().put(new FixedLink(key(origin.dimension()), originBox.get(), key(destination.dimension()), arrivalBlock.asLong()));
            changed = true;
        }
        if (!hasWorkingLink(origin.getServer(), data, destination, arrivalBox.get())) {
            data.links().put(new FixedLink(key(destination.dimension()), arrivalBox.get(), key(origin.dimension()), originBlock.asLong()));
            changed = true;
        }
        if (changed) {
            data.setDirty();
        }
    }

    /** The link of the portal at this block (for the later portal-editing item). */
    public static Optional<FixedLink> linkOf(ServerLevel level, BlockPos portalBlock) {
        return box(level, portalBlock).flatMap(box -> FixedLinkData.get(level.getServer()).links().findFor(key(level.dimension()), box));
    }

    /** Whether the portal at this block has a fixed link of its own or is the target of one. */
    public static boolean isLinked(ServerLevel level, BlockPos portalBlock) {
        Optional<PortalBox> box = box(level, portalBlock);
        if (box.isEmpty()) {
            return false;
        }
        FixedLinkData data = FixedLinkData.get(level.getServer());
        String dim = key(level.dimension());
        if (data.links().findFor(dim, box.get()).isPresent()) {
            return true;
        }
        for (FixedLink link : data.links().all()) {
            BlockPos target = BlockPos.of(link.targetPos());
            if (link.targetDimension().equals(dim) && box.get().contains(target.getX(), target.getY(), target.getZ())) {
                return true;
            }
        }
        return false;
    }

    /** Whether the link's target portal still exists. */
    public static boolean works(MinecraftServer server, FixedLink link) {
        ServerLevel target = server.getLevel(ResourceKey.create(Registries.DIMENSION, Identifier.parse(link.targetDimension())));
        return target != null && isPortal(target, BlockPos.of(link.targetPos()));
    }

    /** Removes the link of the portal at this block and every link that leads into it; returns how many were removed. */
    public static int unlink(ServerLevel level, BlockPos portalBlock) {
        Optional<PortalBox> box = box(level, portalBlock);
        if (box.isEmpty()) {
            return 0;
        }
        FixedLinkData data = FixedLinkData.get(level.getServer());
        String dim = key(level.dimension());
        List<FixedLink> removed = new ArrayList<>(data.links().removePortal(dim, box.get()));
        for (FixedLink link : data.links().all()) {
            BlockPos target = BlockPos.of(link.targetPos());
            if (link.targetDimension().equals(dim) && box.get().contains(target.getX(), target.getY(), target.getZ())) {
                data.links().remove(link);
                removed.add(link);
            }
        }
        if (!removed.isEmpty()) {
            data.setDirty();
        }
        return removed.size();
    }

    /** The box of the nether portal at this block, if there is one. */
    public static Optional<PortalBox> box(ServerLevel level, BlockPos block) {
        return PortalBox.find((x, y, z) -> isPortal(level, new BlockPos(x, y, z)), block.getX(), block.getY(), block.getZ());
    }

    private static boolean hasWorkingLink(MinecraftServer server, FixedLinkData data, ServerLevel level, PortalBox box) {
        return data.links().findFor(key(level.dimension()), box).filter(link -> works(server, link)).isPresent();
    }

    private static boolean isPortal(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.NETHER_PORTAL);
    }

    static String key(ResourceKey<Level> dimension) {
        return dimension.identifier().toString();
    }
}
