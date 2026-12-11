package net.mavenmc.portals.link;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * All fixed links of a server, one per portal. Lookups go through a per-dimension chunk index, so a server with many
 * portals still checks only the few links near the entity (the reference keeps one map per dimension keyed by the exact
 * frame block). Not thread-safe: used on the server thread only.
 */
public final class FixedLinks {
    public static final Codec<FixedLinks> CODEC = FixedLink.CODEC.listOf().xmap(FixedLinks::new, FixedLinks::all);

    private final List<FixedLink> links = new ArrayList<>();
    private final Map<String, Long2ObjectOpenHashMap<List<FixedLink>>> index = new HashMap<>();

    public FixedLinks() {
    }

    public FixedLinks(List<FixedLink> initial) {
        initial.forEach(this::put);
    }

    /** All links, oldest first (for saving and listing). */
    public List<FixedLink> all() {
        return List.copyOf(links);
    }

    public int size() {
        return links.size();
    }

    /** The link of the portal at (or right next to) this block, if any. */
    public Optional<FixedLink> find(String dimension, int x, int y, int z) {
        Long2ObjectOpenHashMap<List<FixedLink>> chunks = index.get(dimension);
        if (chunks == null) {
            return Optional.empty();
        }
        List<FixedLink> bucket = chunks.get(chunkKey(x >> 4, z >> 4));
        if (bucket == null) {
            return Optional.empty();
        }
        for (int i = bucket.size() - 1; i >= 0; i--) {
            FixedLink link = bucket.get(i);
            if (link.box().contains(x, y, z)) {
                return Optional.of(link);
            }
        }
        return Optional.empty();
    }

    /** The link of this portal (a link whose box overlaps it), if any. */
    public Optional<FixedLink> findFor(String dimension, PortalBox box) {
        for (int i = links.size() - 1; i >= 0; i--) {
            FixedLink link = links.get(i);
            if (link.dimension().equals(dimension) && link.box().overlaps(box)) {
                return Optional.of(link);
            }
        }
        return Optional.empty();
    }

    /** Stores a link; an older link of the same portal is replaced. */
    public void put(FixedLink link) {
        removePortal(link.dimension(), link.box());
        links.add(link);
        forEachChunk(link.box(), key -> index.computeIfAbsent(link.dimension(), d -> new Long2ObjectOpenHashMap<>())
                .computeIfAbsent(key, k -> new ArrayList<>()).add(link));
    }

    /** Removes the link of this portal; returns the removed links (empty if there was none). */
    public List<FixedLink> removePortal(String dimension, PortalBox box) {
        List<FixedLink> removed = new ArrayList<>();
        for (FixedLink link : links) {
            if (link.dimension().equals(dimension) && link.box().overlaps(box)) {
                removed.add(link);
            }
        }
        removed.forEach(this::remove);
        return removed;
    }

    /** Removes one link; returns whether it was stored. */
    public boolean remove(FixedLink link) {
        if (!links.remove(link)) {
            return false;
        }
        Long2ObjectOpenHashMap<List<FixedLink>> chunks = index.get(link.dimension());
        forEachChunk(link.box(), key -> {
            List<FixedLink> bucket = chunks.get(key);
            if (bucket != null) {
                bucket.remove(link);
                if (bucket.isEmpty()) {
                    chunks.remove(key);
                }
            }
        });
        return true;
    }

    private static void forEachChunk(PortalBox box, java.util.function.LongConsumer action) {
        int fromX = (box.minX() - PortalBox.MARGIN) >> 4;
        int toX = (box.maxX() + PortalBox.MARGIN) >> 4;
        int fromZ = (box.minZ() - PortalBox.MARGIN) >> 4;
        int toZ = (box.maxZ() + PortalBox.MARGIN) >> 4;
        for (int cx = fromX; cx <= toX; cx++) {
            for (int cz = fromZ; cz <= toZ; cz++) {
                action.accept(chunkKey(cx, cz));
            }
        }
    }

    private static long chunkKey(int chunkX, int chunkZ) {
        return ((long) chunkX << 32) | (chunkZ & 0xFFFFFFFFL);
    }
}
