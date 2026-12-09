package net.mavenmc.healthbar.bar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class BarLayoutTest {
    private record Sprite(BarLayout.Texture texture, int x, int y, int w, int h, int u0, int v0, int u1, int v1, int argb) {
    }

    private static final class Recorder implements BarLayout.Sink {
        final List<Sprite> sprites = new ArrayList<>();
        final List<String> texts = new ArrayList<>();

        @Override
        public void sprite(BarLayout.Texture texture, int x, int y, int w, int h, int u0, int v0, int u1, int v1, int argb) {
            sprites.add(new Sprite(texture, x, y, w, h, u0, v0, u1, v1, argb));
        }

        @Override
        public void text(String text, float centerX, float top, float scale, int argb) {
            texts.add(text);
        }
    }

    @Test
    void fillWidthIsWholePixelsAndNeverZeroWhileAlive() {
        assertEquals(120, BarLayout.fillWidth(120, 1.0F));
        assertEquals(60, BarLayout.fillWidth(120, 0.5F));
        assertEquals(1, BarLayout.fillWidth(120, 0.001F));
        assertEquals(0, BarLayout.fillWidth(120, 0.0F));
    }

    @Test
    void barDrawsFrameEmptyDrainAndFillInOrder() {
        Recorder r = new Recorder();
        BarLayout.layout(BarType.TYPE_1, 10.0F, 20.0F, 15.0F, true, "10 / 20", "Zombie", r);
        assertEquals(4, r.sprites.size());
        Sprite frame = r.sprites.get(0);
        assertEquals(126, frame.w());
        assertEquals(-63, frame.x());
        assertEquals(-11, frame.y());
        Sprite drain = r.sprites.get(2);
        assertEquals(BarLayout.DRAIN, drain.argb());
        assertEquals(30, drain.w());
        Sprite fill = r.sprites.get(3);
        assertEquals(60, fill.w());
        assertEquals(fill.u0() + 60, fill.u1());
        assertEquals(List.of("10 / 20", "Zombie"), r.texts);
    }

    @Test
    void everyBarTypeFitsTheAtlas() {
        for (BarType type : BarType.values()) {
            if (type.kind() != BarType.Kind.BAR) {
                continue;
            }
            for (BarType.Part part : List.of(type.frame(), type.fill(), type.empty())) {
                assertTrue(part.u() + part.width() <= 256 && part.v() + part.height() <= 256, type + " " + part);
            }
            assertTrue(type.fillX() + type.fill().width() <= type.frame().width(), type + " fill wider than frame");
            assertEquals(type.fill().width(), type.empty().width(), type + " fill and empty differ");
        }
    }

    @Test
    void heartRowUsesTwoHealthPerHeartAndHalfHearts() {
        Recorder r = new Recorder();
        BarLayout.layout(BarType.TYPE_4, 7.0F, 10.0F, 7.0F, true, "", null, r);
        long containers = r.sprites.stream().filter(s -> s.texture() == BarLayout.Texture.HEART_CONTAINER).count();
        long full = r.sprites.stream().filter(s -> s.texture() == BarLayout.Texture.HEART_FULL).count();
        long half = r.sprites.stream().filter(s -> s.texture() == BarLayout.Texture.HEART_HALF).count();
        assertEquals(5, containers);
        assertEquals(3, full);
        assertEquals(1, half);
    }

    @Test
    void bigMobsShareTwentyHearts() {
        assertEquals(15.0F, BarLayout.healthPerHeart(300.0F));
        Recorder r = new Recorder();
        BarLayout.layout(BarType.TYPE_4, 300.0F, 300.0F, 300.0F, true, "", null, r);
        assertEquals(20, r.sprites.stream().filter(s -> s.texture() == BarLayout.Texture.HEART_CONTAINER).count());
    }

    @Test
    void singleHeartEmptiesFromTheTop() {
        Recorder r = new Recorder();
        BarLayout.layout(BarType.TYPE_9, 10.0F, 20.0F, 10.0F, true, "", null, r);
        Sprite full = r.sprites.get(1);
        assertEquals(BarLayout.Texture.HEART_FULL, full.texture());
        int rows = 5; // round(9 * 0.5)
        assertEquals(9 - rows, full.v0());
        assertEquals(rows * 2, full.h());
        assertEquals(-18 + (9 - rows) * 2, full.y());
    }

    @Test
    void typeEightIsABigHeartThatEmptiesFromTheRight() {
        Recorder r = new Recorder();
        BarLayout.layout(BarType.TYPE_8, 10.0F, 20.0F, 10.0F, true, "", null, r);
        assertEquals(18, r.sprites.get(0).w());
        Sprite full = r.sprites.get(1);
        assertEquals(5, full.u1());
        assertEquals(10, full.w());
        assertEquals(18, full.h());
    }

    @Test
    void heartCountKeepsTheBigHeart() {
        Recorder plain = new Recorder();
        BarLayout.layout(BarType.TYPE_8, false, 8.0F, 8.0F, 8.0F, true, "", "Sheep", plain);
        Recorder r = new Recorder();
        BarLayout.layout(BarType.TYPE_8, true, 8.0F, 8.0F, 8.0F, true, "8 / 8", "Sheep", r);
        // Same big heart sprites as without the count, plus "8x" instead of the health text.
        assertEquals(plain.sprites, r.sprites);
        assertEquals(18, r.sprites.get(0).w());
        assertEquals(List.of("8x", "Sheep"), r.texts);
    }

    @Test
    void textBelowTheBarForTypesWithoutRoom() {
        Recorder r = new Recorder();
        BarLayout.layout(BarType.TYPE_10, 5.0F, 20.0F, 5.0F, true, "5 / 20", null, r);
        assertEquals(List.of("5 / 20"), r.texts);
    }
}
