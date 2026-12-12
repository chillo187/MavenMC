package net.mavenmc.enchanting.describe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DescriptionTextTest {
    /** The 43 enchantments of Minecraft 26.3 (vanilla data, checked with the api-dump on 2026-12-12). */
    private static final List<String> VANILLA = List.of("aqua_affinity", "bane_of_arthropods", "binding_curse",
            "blast_protection", "breach", "channeling", "density", "depth_strider", "efficiency", "feather_falling",
            "fire_aspect", "fire_protection", "flame", "fortune", "frost_walker", "impaling", "infinity", "knockback",
            "looting", "loyalty", "luck_of_the_sea", "lunge", "lure", "mending", "multishot", "piercing", "power",
            "projectile_protection", "protection", "punch", "quick_charge", "respiration", "riptide", "sharpness",
            "silk_touch", "smite", "soul_speed", "sweeping_edge", "swift_sneak", "thorns", "unbreaking",
            "vanishing_curse", "wind_burst");

    @Test
    void candidatesUseTheThreeKnownSuffixes() {
        assertEquals(List.of("enchantment.minecraft.sharpness.desc", "enchantment.minecraft.sharpness.description",
                "enchantment.minecraft.sharpness.info"), DescriptionText.candidates(DescriptionText.nameKey("minecraft", "sharpness")));
    }

    @Test
    void wrapBreaksAtWordsAndKeepsLongWords() {
        assertEquals(List.of("aaa bbb", "ccc"), DescriptionText.wrap("aaa bbb ccc", 7));
        assertEquals(List.of("abcdefghij", "k"), DescriptionText.wrap("abcdefghij k", 5));
        assertEquals(List.of("one", "two"), DescriptionText.wrap("one\ntwo", 40));
        assertEquals(List.of(), DescriptionText.wrap("   ", 40));
    }

    @Test
    void levelTextIsRomanUpToTen() {
        assertEquals("I", DescriptionText.levelText(1));
        assertEquals("V", DescriptionText.levelText(5));
        assertEquals("X", DescriptionText.levelText(10));
        assertEquals("11", DescriptionText.levelText(11));
    }

    @Test
    void everyVanillaAndTrueCombatEnchantmentHasEnglishAndGermanText() {
        JsonObject en = lang("en_us");
        JsonObject de = lang("de_de");
        assertEquals(en.keySet(), de.keySet(), "English and German keys differ");
        for (String id : VANILLA) {
            assertTrue(en.has("enchantment.minecraft." + id + ".desc"), "missing description: " + id);
        }
        for (String id : Set.of("acrobat", "longfooted", "stamina")) {
            assertTrue(en.has("enchantment.true_combat." + id + ".desc"), "missing description: true_combat:" + id);
        }
        for (String key : en.keySet()) {
            assertTrue(!en.get(key).getAsString().isBlank() && !de.get(key).getAsString().isBlank(), "empty text: " + key);
        }
    }

    private static JsonObject lang(String name) {
        var stream = DescriptionTextTest.class.getResourceAsStream("/assets/true_enchanting/lang/" + name + ".json");
        assertTrue(stream != null, name + " not found");
        return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
    }
}
