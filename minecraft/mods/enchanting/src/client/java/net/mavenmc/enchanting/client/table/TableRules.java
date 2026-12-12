package net.mavenmc.enchanting.client.table;

import net.mavenmc.enchanting.network.RerollRulesPayload;

/** The reroll rules of the server the client is connected to (null: the server does not have True Enchanting). */
public final class TableRules {
    private static volatile RerollRulesPayload rules;

    private TableRules() {
    }

    public static RerollRulesPayload get() {
        return rules;
    }

    public static void set(RerollRulesPayload value) {
        rules = value;
    }
}
