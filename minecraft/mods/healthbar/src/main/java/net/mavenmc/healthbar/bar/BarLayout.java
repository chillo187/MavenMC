package net.mavenmc.healthbar.bar;

/**
 * Where the parts of a health bar go, independent of how they are drawn (world or settings preview). Units are bar
 * pixels; x = 0 is the centre, y grows downwards, and the bar's bottom edge is at y = 0 (name and bar stack upwards,
 * text that does not fit inside the bar goes below it). Whole-pixel positions keep the textures crisp.
 */
public final class BarLayout {
    /** Textures a layout uses. */
    public enum Texture {
        BARS(256, 256),
        HEART_CONTAINER(9, 9),
        HEART_FULL(9, 9),
        HEART_HALF(9, 9);

        public final int width;
        public final int height;

        Texture(int width, int height) {
            this.width = width;
            this.height = height;
        }
    }

    /** Receives the drawing steps in order (back to front). */
    public interface Sink {
        /** A textured rectangle; {@code u0..v1} are texture pixels; {@code argb} tints it. */
        void sprite(Texture texture, int x, int y, int width, int height, int u0, int v0, int u1, int v1, int argb);

        /** Text centred on {@code centerX} with its top at {@code top}, drawn {@code scale} times the font size. */
        void text(String text, float centerX, float top, float scale, int argb);

        /** Width of a text at font size (bar pixels); the default is the vanilla font's 6 px per digit. */
        default int textWidth(String text) {
            return text.length() * 6;
        }
    }

    public static final int WHITE = 0xFFFFFFFF;
    /** The trailing part that shows the health just lost (spec H10). */
    public static final int DRAIN = 0x99FFFFFF;
    public static final float NAME_SCALE = 1.5F;
    public static final int FONT_HEIGHT = 8;
    private static final int HEART = 9;
    private static final int HEART_STEP = 8;
    private static final int HEARTS_PER_ROW = 10;
    private static final int MAX_HEARTS = 20;

    private BarLayout() {
    }

    /**
     * Lays out one health bar.
     *
     * @param health      current health
     * @param max         maximum health
     * @param drainHealth health shown by the trailing "just lost" part (≥ health; equal = no trail)
     * @param bar         whether the bar itself is drawn
     * @param text        health text ("" = none)
     * @param name        name above the bar (null = none)
     */
    public static void layout(BarType type, float health, float max, float drainHealth, boolean bar, String text,
                              String name, Sink sink) {
        layout(type, false, health, max, drainHealth, bar, text, name, sink);
    }

    /**
     * Lays out one health bar; with {@code count} (health text "40x") the single-heart types 8 and 9 keep their big
     * heart unchanged and get the count to its left (owner request 2026-12-09). Other types show no text for it.
     */
    public static void layout(BarType type, boolean count, float health, float max, float drainHealth, boolean bar,
                              String text, String name, Sink sink) {
        float fraction = fraction(health, max);
        boolean counter = count && type.kind() == BarType.Kind.SINGLE_HEART;
        if (count) {
            text = "";
        }
        int top = 0;
        if (bar) {
            switch (type.kind()) {
                case BAR -> top = bar(type, fraction, fraction(drainHealth, max), text, sink);
                case HEART_ROW -> top = heartRow(health, max, sink);
                case SINGLE_HEART -> top = singleHeart(type.fillX(), type.horizontal(), fraction, sink);
            }
            if (counter) {
                count(health, HEART * type.fillX(), sink);
            }
        }
        // The counter is the health text itself.
        boolean inside = bar && (type.kind() == BarType.Kind.BAR && type.textInside() || counter);
        if (!text.isEmpty() && !inside) {
            if (bar) {
                sink.text(text, 0.0F, 2.0F, 0.75F, WHITE);
            } else {
                sink.text(text, 0.0F, top - FONT_HEIGHT, 1.0F, WHITE);
                top -= FONT_HEIGHT + 1;
            }
        }
        if (name != null && !name.isEmpty()) {
            sink.text(name, 0.0F, top - 2 - FONT_HEIGHT * NAME_SCALE, NAME_SCALE, WHITE);
        }
    }

    /** Health fraction 0–1. */
    public static float fraction(float health, float max) {
        if (max <= 0.0F) {
            return 0.0F;
        }
        return Math.clamp(health / max, 0.0F, 1.0F);
    }

    /** Width in whole pixels of a fill that is {@code fraction} full; at least 1 while anything is left. */
    public static int fillWidth(int full, float fraction) {
        if (fraction <= 0.0F) {
            return 0;
        }
        return Math.clamp(Math.round(full * fraction), 1, full);
    }

    private static int bar(BarType type, float fraction, float drainFraction, String text, BarLayout.Sink sink) {
        BarType.Part frame = type.frame();
        BarType.Part fill = type.fill();
        BarType.Part empty = type.empty();
        int left = -frame.width() / 2;
        int top = -frame.height();
        sink.sprite(Texture.BARS, left, top, frame.width(), frame.height(), frame.u(), frame.v(),
                frame.u() + frame.width(), frame.v() + frame.height(), WHITE);
        int x = left + type.fillX();
        int y = top + type.fillY();
        sink.sprite(Texture.BARS, x, y, empty.width(), empty.height(), empty.u(), empty.v(),
                empty.u() + empty.width(), empty.v() + empty.height(), WHITE);
        int filled = fillWidth(fill.width(), fraction);
        int drained = Math.max(filled, fillWidth(fill.width(), drainFraction));
        if (drained > filled) {
            sink.sprite(Texture.BARS, x + filled, y, drained - filled, fill.height(), fill.u() + filled, fill.v(),
                    fill.u() + drained, fill.v() + fill.height(), DRAIN);
        }
        if (filled > 0) {
            sink.sprite(Texture.BARS, x, y, filled, fill.height(), fill.u(), fill.v(), fill.u() + filled,
                    fill.v() + fill.height(), WHITE);
        }
        if (!text.isEmpty() && type.textInside()) {
            sink.text(text, 0.0F, top + (frame.height() - FONT_HEIGHT) / 2.0F + 1.0F, 1.0F, WHITE);
        }
        return top;
    }

    /** Health per heart: 2 like the player's hearts; big mobs share 20 hearts. */
    public static float healthPerHeart(float max) {
        return max <= MAX_HEARTS * 2 ? 2.0F : max / MAX_HEARTS;
    }

    private static int heartRow(float health, float max, Sink sink) {
        float perHeart = healthPerHeart(max);
        int hearts = Math.clamp((int) Math.ceil(max / perHeart), 1, MAX_HEARTS);
        int rows = (hearts + HEARTS_PER_ROW - 1) / HEARTS_PER_ROW;
        int columns = Math.min(hearts, HEARTS_PER_ROW);
        int width = (columns - 1) * HEART_STEP + HEART;
        int left = -width / 2;
        int top = -(rows - 1) * (HEART + 1) - HEART;
        for (int i = 0; i < hearts; i++) {
            int x = left + (i % HEARTS_PER_ROW) * HEART_STEP;
            // First row at the bottom, like the player's hearts.
            int y = -HEART - (i / HEARTS_PER_ROW) * (HEART + 1);
            sink.sprite(Texture.HEART_CONTAINER, x, y, HEART, HEART, 0, 0, HEART, HEART, WHITE);
            float rest = health - i * perHeart;
            if (rest >= perHeart - 0.001F) {
                sink.sprite(Texture.HEART_FULL, x, y, HEART, HEART, 0, 0, HEART, HEART, WHITE);
            } else if (rest > 0.0F) {
                sink.sprite(Texture.HEART_HALF, x, y, HEART, HEART, 0, 0, HEART, HEART, WHITE);
            }
        }
        return top;
    }

    /** "40x" for the heart count; the number is the current health like the reference screenshot. */
    public static String counterText(float health) {
        return HealthText.number(health) + "x";
    }

    /** The count text left of the big heart ({@code size} pixels, centred on x = 0), vertically centred on it. */
    private static void count(float health, int size, Sink sink) {
        String text = counterText(health);
        int width = sink.textWidth(text);
        float right = -size / 2.0F - 2.0F;
        sink.text(text, right - width / 2.0F, -size / 2.0F - FONT_HEIGHT / 2.0F, 1.0F, WHITE);
    }

    private static int singleHeart(int factor, boolean horizontal, float fraction, Sink sink) {
        int size = HEART * factor;
        int left = -size / 2;
        int top = -size;
        sink.sprite(Texture.HEART_CONTAINER, left, top, size, size, 0, 0, HEART, HEART, WHITE);
        int rows = fraction <= 0.0F ? 0 : Math.clamp(Math.round(HEART * fraction), 1, HEART);
        if (rows > 0 && horizontal) {
            // Empties from the right: the left `rows` texture columns stay visible.
            sink.sprite(Texture.HEART_FULL, left, top, rows * factor, size, 0, 0, rows, HEART, WHITE);
        } else if (rows > 0) {
            // Empties from the top: the lower `rows` texture rows stay visible.
            sink.sprite(Texture.HEART_FULL, left, top + (HEART - rows) * factor, size, rows * factor, 0, HEART - rows,
                    HEART, HEART, WHITE);
        }
        return top;
    }
}
