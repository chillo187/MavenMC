package net.mavenmc.portals.link;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class FixedLinksTest {
    private static final String OVERWORLD = "minecraft:overworld";
    private static final String NETHER = "minecraft:the_nether";

    private static FixedLink link(String dim, int x, int z, long target) {
        return new FixedLink(dim, new PortalBox(x, 64, z, x + 1, 66, z), dim.equals(OVERWORLD) ? NETHER : OVERWORLD, target);
    }

    @Test
    void findsTheLinkAnywhereInThePortal() {
        FixedLinks links = new FixedLinks();
        links.put(link(OVERWORLD, 10, 5, 7L));
        assertEquals(7L, links.find(OVERWORLD, 10, 64, 5).orElseThrow().targetPos());
        assertEquals(7L, links.find(OVERWORLD, 11, 66, 5).orElseThrow().targetPos());
        assertTrue(links.find(OVERWORLD, 12, 65, 6).isPresent(), "one block outside still counts");
        assertTrue(links.find(OVERWORLD, 30, 65, 5).isEmpty(), "another place");
        assertTrue(links.find(NETHER, 10, 64, 5).isEmpty(), "another dimension");
    }

    @Test
    void portalsAcrossAChunkBorderAreFound() {
        FixedLinks links = new FixedLinks();
        links.put(link(OVERWORLD, 15, -1, 1L)); // x 15..16 crosses the border between chunk 0 and 1, z -1 is chunk -1
        assertTrue(links.find(OVERWORLD, 15, 65, -1).isPresent());
        assertTrue(links.find(OVERWORLD, 16, 65, -1).isPresent());
        assertTrue(links.find(OVERWORLD, 16, 65, 0).isPresent(), "edge margin reaches into the next chunk");
    }

    @Test
    void onePortalHasOneLink() {
        FixedLinks links = new FixedLinks();
        links.put(link(OVERWORLD, 10, 5, 1L));
        links.put(link(OVERWORLD, 10, 5, 2L));
        assertEquals(1, links.size());
        assertEquals(2L, links.find(OVERWORLD, 10, 65, 5).orElseThrow().targetPos());
    }

    @Test
    void removingAPortalRemovesItsLinkOnly() {
        FixedLinks links = new FixedLinks();
        links.put(link(OVERWORLD, 10, 5, 1L));
        links.put(link(OVERWORLD, 40, 5, 2L));
        assertEquals(1, links.removePortal(OVERWORLD, new PortalBox(10, 65, 5, 10, 65, 5)).size());
        assertTrue(links.find(OVERWORLD, 10, 65, 5).isEmpty());
        assertTrue(links.find(OVERWORLD, 40, 65, 5).isPresent());
        assertFalse(links.remove(link(OVERWORLD, 10, 5, 1L)), "already gone");
    }

    @Test
    void survivesSavingAndLoading() {
        FixedLinks links = new FixedLinks();
        links.put(link(OVERWORLD, 10, 5, 1L));
        links.put(link(NETHER, 2, 1, -9L));
        JsonElement json = FixedLinks.CODEC.encodeStart(JsonOps.INSTANCE, links).getOrThrow();
        FixedLinks loaded = FixedLinks.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(links.all(), loaded.all());
        assertEquals(-9L, loaded.find(NETHER, 3, 66, 1).orElseThrow().targetPos(), "index rebuilt after loading");
    }
}
