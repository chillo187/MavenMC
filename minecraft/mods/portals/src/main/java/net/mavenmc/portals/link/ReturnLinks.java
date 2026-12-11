package net.mavenmc.portals.link;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The ways back one player remembers, newest last. Immutable; every change returns a new value (changes happen only when
 * the player changes dimension, so copying a few dozen entries is cheap).
 *
 * <p>Optimised against the reference (NetherPortalFix): one entry per arrival portal (a new trip through the same portal
 * replaces the old entry), at most {@link #MAX_LINKS} entries (the oldest is dropped), and broken entries are removed
 * when they are found.
 */
public record ReturnLinks(List<ReturnLink> links) {
    public static final int MAX_LINKS = 64;
    public static final ReturnLinks EMPTY = new ReturnLinks(List.of());
    public static final Codec<ReturnLinks> CODEC = ReturnLink.CODEC.listOf().xmap(ReturnLinks::new, ReturnLinks::links);

    public ReturnLinks {
        links = List.copyOf(links);
    }

    /** The newest link whose arrival portal contains this block and that leads into {@code targetDimension}. */
    public Optional<ReturnLink> find(String dimension, int x, int y, int z, String targetDimension) {
        for (int i = links.size() - 1; i >= 0; i--) {
            ReturnLink link = links.get(i);
            if (link.matchesArrival(dimension, x, y, z) && link.originDimension().equals(targetDimension)) {
                return Optional.of(link);
            }
        }
        return Optional.empty();
    }

    /** Adds a link; older links of the same arrival portal are replaced, and the oldest link goes when the list is full. */
    public ReturnLinks with(ReturnLink link) {
        List<ReturnLink> next = new ArrayList<>(links.size() + 1);
        for (ReturnLink existing : links) {
            if (!existing.sameArrivalAs(link)) {
                next.add(existing);
            }
        }
        next.add(link);
        while (next.size() > MAX_LINKS) {
            next.removeFirst();
        }
        return new ReturnLinks(next);
    }

    /** Removes a link (e.g. because its origin portal no longer exists). */
    public ReturnLinks without(ReturnLink link) {
        if (!links.contains(link)) {
            return this;
        }
        List<ReturnLink> next = new ArrayList<>(links);
        next.remove(link);
        return new ReturnLinks(next);
    }
}
