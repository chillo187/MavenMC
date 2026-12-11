package net.mavenmc.portals.type;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class PortalTypeTest {
    private static DataResult<PortalType> parse(String json) {
        return PortalType.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
    }

    @Test
    void theExampleFromTheSpecParses() {
        PortalType type = parse("""
                {
                  "frame": ["minecraft:glowstone"],
                  "from": ["minecraft:overworld"],
                  "to": "minecraft:the_end",
                  "scale": 1.0,
                  "color": "#E0C040",
                  "ignition": { "type": "item", "item": "minecraft:ender_eye" },
                  "shapes": { "upright": true, "lying": true }
                }""").getOrThrow();
        assertEquals(List.of(Identifier.withDefaultNamespace("glowstone")), type.frame());
        assertEquals(Identifier.withDefaultNamespace("the_end"), type.to());
        assertEquals(Optional.of(0xE0C040), type.color());
        assertEquals(PortalType.Ignition.Kind.ITEM, type.ignition().type());
        assertTrue(type.shapes().lying());
    }

    @Test
    void onlyFrameAndTargetAreRequired() {
        PortalType type = parse("{\"frame\": [\"minecraft:gold_block\"], \"to\": \"minecraft:the_nether\"}").getOrThrow();
        assertEquals(List.of(PortalType.OVERWORLD), type.from(), "default start dimension");
        assertEquals(1.0, type.scale());
        assertTrue(type.color().isEmpty(), "vanilla look");
        assertEquals(PortalType.Ignition.Kind.FIRE, type.ignition().type());
        assertTrue(type.shapes().upright() && !type.shapes().lying());
    }

    @Test
    void mistakesAreReported() {
        assertTrue(parse("{\"frame\": [], \"to\": \"minecraft:the_end\"}").isError(), "no frame block");
        assertTrue(parse("{\"frame\": [\"minecraft:stone\"]}").isError(), "no target");
        assertTrue(parse("{\"frame\": [\"minecraft:stone\"], \"to\": \"minecraft:the_end\", \"color\": \"red\"}").isError(), "colour");
        assertTrue(parse("{\"frame\": [\"minecraft:stone\"], \"to\": \"minecraft:the_end\", \"scale\": 0}").isError(), "scale");
        assertTrue(parse("{\"frame\": [\"minecraft:stone\"], \"to\": \"minecraft:the_end\", \"ignition\": {\"type\": \"item\"}}").isError(),
                "item ignition without item");
        assertTrue(parse("{\"frame\": [\"minecraft:stone\"], \"to\": \"minecraft:the_end\", \"shapes\": {\"upright\": false}}").isError(),
                "no shape allowed");
    }

    @Test
    void theColourIsWrittenBackAsHex() {
        assertEquals("\"#00A0FF\"", PortalType.HEX_COLOR.encodeStart(JsonOps.INSTANCE, 0x00A0FF).getOrThrow().toString());
        assertFalse(PortalType.HEX_COLOR.parse(JsonOps.INSTANCE, JsonParser.parseString("\"#12345\"")).isSuccess());
    }
}
