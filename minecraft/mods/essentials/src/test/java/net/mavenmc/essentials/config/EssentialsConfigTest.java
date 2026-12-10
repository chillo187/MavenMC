package net.mavenmc.essentials.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

class EssentialsConfigTest {
    @Test
    void allOptionsStandSideBySideInTheFile() {
        JsonObject json = EssentialsConfig.CODEC.encodeStart(JsonOps.INSTANCE, EssentialsConfig.DEFAULTS).getOrThrow().getAsJsonObject();
        assertTrue(json.has("sorting") && json.has("shiftDrag") && json.has("autoRefill"));
        assertEquals(EssentialsConfig.DEFAULTS, EssentialsConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
    }

    /** Files written before the options were grouped and before auto refill existed. */
    @Test
    void olderFilesKeepTheirValues() {
        EssentialsConfig config = EssentialsConfig.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(
                "{\"includeHotbar\": true, \"sortOrder\": \"name\", \"wheelMove\": false}")).getOrThrow();
        assertTrue(config.inventory().includeHotbar());
        assertEquals(SortOrder.NAME, config.inventory().sortOrder());
        assertFalse(config.mouse().wheelMove());
        assertEquals(RefillSettings.DEFAULTS, config.refill());
    }
}
