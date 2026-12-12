package net.mavenmc.portals.style;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.mavenmc.portals.config.PortalsConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * Surface and particles of a portal (owner request 2026-12-12), stored like the colour as block-state properties of the
 * nether portal block (and the lying portal, which extends it): no block entity, no per-tick cost.
 */
public final class PortalStyles {
    public static final EnumProperty<PortalSurface> SURFACE = EnumProperty.create("portal_surface", PortalSurface.class);
    public static final EnumProperty<PortalParticle> PARTICLE = EnumProperty.create("portal_particle", PortalParticle.class);

    /** Changing the style changes the look only: no neighbour updates, like recolouring. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Style of the portal the current traveller left from, while the destination is prepared (server thread). */
    private static PortalSurface travellingSurface = PortalSurface.NETHER;
    private static PortalParticle travellingParticle = PortalParticle.AUTO;

    private PortalStyles() {
    }

    public static PortalSurface surfaceOf(BlockState state) {
        return state.hasProperty(SURFACE) ? state.getValue(SURFACE) : PortalSurface.NETHER;
    }

    public static PortalParticle particleOf(BlockState state) {
        return state.hasProperty(PARTICLE) ? state.getValue(PARTICLE) : PortalParticle.AUTO;
    }

    /** The particles the portal really shows ("automatic" resolved to the surface's preset). */
    public static PortalParticle effectiveParticle(BlockState state) {
        PortalParticle particle = particleOf(state);
        return particle == PortalParticle.AUTO ? surfaceOf(state).preset() : particle;
    }

    /** The same state with the given style (unchanged for blocks without the properties). */
    public static BlockState with(BlockState state, PortalSurface surface, PortalParticle particle) {
        return state.hasProperty(SURFACE) ? state.setValue(SURFACE, surface).setValue(PARTICLE, particle) : state;
    }

    /** Gives every connected block of the portal at {@code pos} the style; returns how many blocks were changed. */
    public static int restyle(LevelAccessor level, BlockPos pos, PortalSurface surface, PortalParticle particle) {
        BlockState start = level.getBlockState(pos);
        if (!start.hasProperty(SURFACE)) {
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
            BlockState styled = with(state, surface, particle);
            if (styled != state) {
                level.setBlock(current, styled, FLAGS);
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

    /** Surface and particles in one number (for payloads and saved blueprints); 0 = nether surface, automatic particles. */
    public static int pack(PortalSurface surface, PortalParticle particle) {
        return surface.ordinal() * 64 + particle.ordinal();
    }

    public static PortalSurface surfaceOf(int style) {
        return PortalSurface.values()[Math.floorMod(style / 64, PortalSurface.values().length)];
    }

    public static PortalParticle particleOf(int style) {
        return PortalParticle.values()[Math.floorMod(style % 64, PortalParticle.values().length)];
    }

    /** The same state with the packed style. */
    public static BlockState with(BlockState state, int style) {
        return with(state, surfaceOf(style), particleOf(style));
    }

    /** Remembers the style of the portal an entity is leaving through. */
    public static void startJourney(BlockState entryPortal) {
        travellingSurface = surfaceOf(entryPortal);
        travellingParticle = particleOf(entryPortal);
    }

    public static void endJourney() {
        travellingSurface = PortalSurface.NETHER;
        travellingParticle = PortalParticle.AUTO;
    }

    /** A portal was just built at the destination: give it the traveller's style. */
    public static void styleCreatedPortal(LevelAccessor level, BlockPos inside) {
        if (travellingSurface != PortalSurface.NETHER || travellingParticle != PortalParticle.AUTO) {
            restyle(level, inside, travellingSurface, travellingParticle);
        }
    }
}
