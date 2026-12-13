package net.mavenmc.enchanting.effect;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class NewEnchantmentsTest {
    private static final List<String> E6 = List.of("illagers_bane", "frostbite", "executioner", "ambush", "beheading",
            "frostshot", "quickdraw", "longshot", "steady_aim");
    private static final List<String> E7 = List.of("replenish", "auto_smelt", "vein_miner", "steadfast", "cushioning",
            "featherstep", "silk_step", "last_stand", "smartstop", "glider", "counterguard");
    private static final List<String> CURSES = List.of("fragility_curse", "irreparability_curse");

    @Test
    void freezeAddsUpToFullyFrozenAndNeverLowers() {
        assertEquals(60, EffectMath.frozenTicks(0, 60, 140));
        assertEquals(140, EffectMath.frozenTicks(100, 60, 140));
        assertEquals(200, EffectMath.frozenTicks(200, 60, 140));
    }

    @Test
    void healthBelowAndDistanceLimits() {
        assertTrue(HealthBelow.below(5, 20, 0.3f));
        assertFalse(HealthBelow.below(6, 20, 0.3f));
        assertFalse(HealthBelow.below(0, 0, 0.3f));
        assertTrue(AttackerDistance.inRange(16, 16, 32));
        assertFalse(AttackerDistance.inRange(32, 16, 32));
        assertTrue(AttackerDistance.inRange(100, 32, Float.MAX_VALUE));
    }

    @Test
    void quickdrawScalesTicks() {
        assertEquals(10, EffectMath.quickdrawTicks(10, 0));
        assertEquals(12, EffectMath.quickdrawTicks(10, 1));
        assertEquals(13, EffectMath.quickdrawTicks(10, 2));
        assertEquals(0, EffectMath.quickdrawTicks(0, 2));
    }

    @Test
    void everyNewEnchantmentHasDataTextsAndIsObtainable() {
        JsonObject en = json("/assets/true_enchanting/lang/en_us.json");
        JsonObject de = json("/assets/true_enchanting/lang/de_de.json");
        String obtainable = json("/data/minecraft/tags/enchantment/non_treasure.json").toString();
        String loot = json("/data/minecraft/tags/enchantment/on_random_loot.json").toString();
        String curse = json("/data/minecraft/tags/enchantment/curse.json").toString();
        for (String name : CURSES) {
            assertTrue(loot.contains("true_enchanting:" + name) && curse.contains("true_enchanting:" + name), name + " must be a loot-only curse");
            assertFalse(obtainable.contains("true_enchanting:" + name), name + " must not be in the table");
        }
        for (String name : concat()) {
            JsonObject data = json("/data/true_enchanting/enchantment/" + name + ".json");
            String key = "enchantment.true_enchanting." + name;
            assertEquals(key, data.getAsJsonObject("description").get("translate").getAsString(), name);
            for (JsonObject lang : List.of(en, de)) {
                assertTrue(lang.has(key) && lang.has(key + ".desc"), "missing text: " + name);
            }
            assertTrue(obtainable.contains("true_enchanting:" + name) || CURSES.contains(name), name + " is not obtainable");
        }
    }

    @Test
    void e7NumbersStayModest() {
        assertEquals(40, EffectMath.lastStandTicks(1));
        assertEquals(90, EffectMath.counterguardTicks(3));
        assertEquals(0.94, EffectMath.gliderFactor(3), 1e-9);
        assertTrue(EffectMath.FEATHERSTEP_CHANCE_PER_LEVEL * 3 < 1.0f, "Featherstep never hides every step");
    }

    private static List<String> concat() {
        return java.util.stream.Stream.of(E6, E7, CURSES).flatMap(List::stream).toList();
    }

    private static JsonObject json(String path) {
        var stream = NewEnchantmentsTest.class.getResourceAsStream(path);
        assertTrue(stream != null, path + " not found");
        return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
    }
}
