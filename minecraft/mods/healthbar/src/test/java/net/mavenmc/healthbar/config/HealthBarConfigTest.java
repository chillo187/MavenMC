package net.mavenmc.healthbar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.Set;
import net.mavenmc.healthbar.bar.BarType;
import org.junit.jupiter.api.Test;

class HealthBarConfigTest {
    @Test
    void defaultsFollowTheOwnerDecisions() {
        HealthBarConfig d = HealthBarConfig.DEFAULTS;
        assertEquals(BarType.TYPE_1, d.barType());
        assertEquals(24, d.range());
        assertTrue(d.showHovered() && d.showDamaged() && !d.showAggressive() && !d.showAlways());
        assertTrue(d.hostile() && d.passive() && d.pets() && !d.players() && !d.self());
        assertTrue(d.blacklistIds().containsAll(Set.of("minecraft:ender_dragon", "minecraft:wither", "true_weapons:training_dummy")));
    }

    @Test
    void roundTripAndMissingFieldsUseDefaults() {
        HealthBarConfig changed = HealthBarConfig.DEFAULTS.with(b -> {
            b.barType = BarType.TYPE_6;
            b.scale = 150;
        });
        JsonObject json = HealthBarConfig.CODEC.encodeStart(JsonOps.INSTANCE, changed).getOrThrow().getAsJsonObject();
        assertEquals(changed, HealthBarConfig.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow());
        JsonObject partial = new JsonObject();
        partial.addProperty("range", 40);
        HealthBarConfig parsed = HealthBarConfig.CODEC.parse(JsonOps.INSTANCE, partial).getOrThrow();
        assertEquals(40, parsed.range());
        assertEquals(BarType.TYPE_1, parsed.barType());
    }

    @Test
    void blacklistAcceptsShortNamesAndSpaces() {
        HealthBarConfig c = HealthBarConfig.DEFAULTS.with(b -> b.blacklist = " cow ,Minecraft:Pig,, mymod:boss ");
        assertEquals(Set.of("minecraft:cow", "minecraft:pig", "mymod:boss"), c.blacklistIds());
    }

    @Test
    void builderClampsValues() {
        HealthBarConfig c = HealthBarConfig.DEFAULTS.with(b -> {
            b.scale = 9999;
            b.range = 0;
        });
        assertEquals(HealthBarConfig.MAX_SCALE, c.scale());
        assertEquals(HealthBarConfig.MIN_RANGE, c.range());
    }
}
