package net.mavenmc.enchanting.network;

import net.mavenmc.enchanting.TrueEnchanting;

/**
 * The rules in force. The client stores what its server sent; code that runs on both sides (slot checks,
 * grindstone result) uses that when present and the own settings otherwise (server, singleplayer).
 */
public final class Rules {
    private static volatile RulesPayload fromServer;

    private Rules() {
    }

    /** What the connected server sent (client only; null without connection or without True Enchanting there). */
    public static RulesPayload fromServer() {
        return fromServer;
    }

    public static void setFromServer(RulesPayload rules) {
        fromServer = rules;
    }

    /** The rules for shared server/client code. */
    public static RulesPayload current() {
        RulesPayload received = fromServer;
        return received != null ? received : RulesPayload.of(TrueEnchanting.config());
    }
}
