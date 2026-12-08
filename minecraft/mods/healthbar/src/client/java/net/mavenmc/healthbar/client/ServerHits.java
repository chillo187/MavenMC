package net.mavenmc.healthbar.client;

import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Exact hits from the integrated server in singleplayer (owner request 2026-12-08: show the real damage, not only
 * the health that was left). The server thread adds every hit with its damage after armour and enchantments – before
 * the health is clamped at 0 – and who caused it; the client tick turns them into numbers. On a multiplayer server
 * the client only sees health changes, so the numbers stay limited to the health that was left there.
 */
public final class ServerHits {
    /** One hit on the server: entity id, damage after armour/enchantments, id of the causing entity or -1. */
    public record Hit(int entityId, float damage, int attackerId) {
    }

    private static final ConcurrentLinkedQueue<Hit> HITS = new ConcurrentLinkedQueue<>();
    /** Set by the client while numbers are on in singleplayer, so nothing piles up otherwise. */
    private static volatile boolean listening;

    private ServerHits() {
    }

    static void listen(boolean on) {
        listening = on;
        if (!on) {
            HITS.clear();
        }
    }

    public static boolean listening() {
        return listening;
    }

    /** Server thread (integrated server only). */
    public static void add(int entityId, float damage, int attackerId) {
        if (listening && damage > 0.0F && HITS.size() < 4096) {
            HITS.add(new Hit(entityId, damage, attackerId));
        }
    }

    /** Client thread: the next hit or null. */
    static Hit poll() {
        return HITS.poll();
    }
}
