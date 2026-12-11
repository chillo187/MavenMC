package net.mavenmc.portals.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class ReturnLinksTest {
    private static final String NETHER = "minecraft:the_nether";
    private static final String OVERWORLD = "minecraft:overworld";

    /** Arrival portal in the nether: inner blocks x 10..11, y 64..66, z 5. */
    private static ReturnLink link(int x, long originPos) {
        return new ReturnLink(NETHER, x, 64, 5, x + 1, 66, 5, OVERWORLD, originPos);
    }

    @Test
    void findsTheLinkAnywhereInsideTheArrivalPortal() {
        ReturnLinks links = ReturnLinks.EMPTY.with(link(10, 42L));
        assertEquals(42L, links.find(NETHER, 10, 64, 5, OVERWORLD).orElseThrow().originPos());
        assertEquals(42L, links.find(NETHER, 11, 66, 5, OVERWORLD).orElseThrow().originPos());
        assertTrue(links.find(NETHER, 12, 65, 6, OVERWORLD).isPresent(), "one block outside still counts");
    }

    @Test
    void ignoresOtherPortalsDimensionsAndTargets() {
        ReturnLinks links = ReturnLinks.EMPTY.with(link(10, 42L));
        assertTrue(links.find(NETHER, 20, 64, 5, OVERWORLD).isEmpty(), "another portal");
        assertTrue(links.find(OVERWORLD, 10, 64, 5, OVERWORLD).isEmpty(), "same coordinates, other dimension");
        assertTrue(links.find(NETHER, 10, 64, 5, "minecraft:the_end").isEmpty(), "link leads elsewhere");
    }

    @Test
    void aNewTripThroughTheSamePortalReplacesTheOldLink() {
        ReturnLinks links = ReturnLinks.EMPTY.with(link(10, 1L)).with(link(20, 2L)).with(link(10, 3L));
        assertEquals(2, links.links().size());
        assertEquals(3L, links.find(NETHER, 10, 65, 5, OVERWORLD).orElseThrow().originPos());
        assertEquals(2L, links.find(NETHER, 20, 65, 5, OVERWORLD).orElseThrow().originPos());
    }

    @Test
    void theListStaysBoundedAndDropsTheOldest() {
        ReturnLinks links = ReturnLinks.EMPTY;
        for (int i = 0; i <= ReturnLinks.MAX_LINKS; i++) {
            links = links.with(link(i * 10, i));
        }
        assertEquals(ReturnLinks.MAX_LINKS, links.links().size());
        assertTrue(links.find(NETHER, 0, 65, 5, OVERWORLD).isEmpty(), "oldest dropped");
        assertTrue(links.find(NETHER, ReturnLinks.MAX_LINKS * 10, 65, 5, OVERWORLD).isPresent(), "newest kept");
    }

    @Test
    void withoutRemovesOnlyThatLink() {
        ReturnLink a = link(10, 1L);
        ReturnLink b = link(20, 2L);
        ReturnLinks links = ReturnLinks.EMPTY.with(a).with(b).without(a);
        assertFalse(links.links().contains(a));
        assertTrue(links.links().contains(b));
        assertSame(links, links.without(a), "removing a missing link changes nothing");
    }

    @Test
    void survivesSavingAndLoading() {
        ReturnLinks links = ReturnLinks.EMPTY.with(link(10, 1L)).with(link(20, -5L));
        JsonElement json = ReturnLinks.CODEC.encodeStart(JsonOps.INSTANCE, links).getOrThrow();
        assertEquals(links, ReturnLinks.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    @Test
    void rejectsAnEmptyBox() {
        assertThrows(IllegalArgumentException.class, () -> new ReturnLink(NETHER, 5, 0, 0, 4, 0, 0, OVERWORLD, 0L));
    }
}
