package net.mavenmc.combat.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.stamina.StaminaState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The stamina display in one of three styles (setting "Stamina display"): the wheel, a bar or arrows (10 points
 * each). All three show stamina points only: armor makes actions cost more, it never changes the display.
 *
 * <p>The stamina wheel next to the crosshair: a ring that fills clockwise from the top. A full ring is a full wheel
 * ({@link StaminaState#WHEEL} points); only the part the player has (base plus bonuses) is drawn, so the wheel
 * visibly grows with bonuses. Green while there is stamina, red while exhausted. Shown while it is not full
 * (setting "Cooldown display"). Drawn from merged pixel runs that are only recomputed when the wheel changes.
 *
 * <p>With True HUD installed the same drawing runs as the module {@code true_combat:stamina} instead.
 */
public final class StaminaHud implements HudElement {
    /** Outer radius in GUI pixels; the element is {@code 2 * RADIUS} wide and high. */
    static final int RADIUS = 8;
    private static final float INNER_RADIUS = 4.5F;
    static final int SIZE = 2 * RADIUS;
    /** Centre of the wheel relative to the screen centre (to the upper right of the crosshair). */
    static final int OFFSET_X = 20;
    static final int OFFSET_Y = -12;

    private static final int NONE = 0;
    static final int FILL_COLOR = 0xF040D040;
    static final int EXHAUSTED_COLOR = 0xF0E03C32;
    private static final int TRACK_COLOR = 0x70000000;
    private static final boolean TRUE_HUD = FabricLoader.getInstance().isModLoaded("true_hud");

    /** Whether the wheel has something to show (stamina in use and the display setting). */
    public static boolean hasContent(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.player.isSpectator() || !StaminaClient.used()) {
            return false;
        }
        if (style() == CombatConfig.StaminaDisplay.TILES) {
            // The arrows sit in the status bar row above the hunger bar: shown like the other status bars (whenever
            // the survival bars are), unless the display is switched off.
            return TrueCombat.config().cooldownDisplay() != CombatConfig.CooldownDisplay.OFF
                    && minecraft.gameMode != null && minecraft.gameMode.canHurtPlayer();
        }
        return switch (TrueCombat.config().cooldownDisplay()) {
            case OFF -> false;
            case ALWAYS -> true;
            case WHILE_RECHARGING -> StaminaClient.exhausted() || StaminaClient.stamina() < StaminaClient.max() - 0.01F;
        };
    }

    /** Pixel runs of the ring: row, first column, end column, colour (recomputed only when the wheel changes). */
    private static final int[] RUNS = new int[4 * SIZE * (SIZE + 1)];
    private static int runCount;
    private static float cachedOwned = -1.0F;
    private static float cachedFilled = -1.0F;
    private static int cachedFill;

    /** Bar: GUI pixels per stamina point (a full wheel of 100 points is 80 pixels long). */
    private static final float BAR_PIXELS_PER_POINT = 0.8F;
    static final int BAR_HEIGHT = 2;
    /** Distance from the screen centre (crosshair) to the top of the bar or the tiles. */
    static final int BELOW_CROSSHAIR = 9;
    /** Tiles: one arrow per {@link #POINTS_PER_TILE} stamina points (armor changes the costs, never the display). */
    static final float POINTS_PER_TILE = 10.0F;
    /** Arrow sprite: '.' empty, 'o' outline, 'L' light upper arm, 'M' tip, 'D' darker lower arm. */
    private static final String[] ARROW = {
            ".ooo.....",
            "oLLLo....",
            ".oLLLo...",
            "..oLLLo..",
            "...oMMMo.",
            "..oDDDo..",
            ".oDDDo...",
            "oDDDo....",
            ".ooo....."
    };
    private static final int TILE_WIDTH = 9;
    private static final int TILE_HEIGHT = ARROW.length;
    /** Horizontal step from one arrow to the next (they nest like ">>>"). */
    private static final int TILE_STEP = 6;
    private static final int MAX_TILES = 10;
    /** Arrows: centred over the hunger bar (its middle is 50 pixels right of the screen centre)... */
    static final int ARROWS_CENTRE_X = 50;
    /** ...in the row of the armor bar (its bottom is 40 pixels above the screen bottom). */
    static final int ARROWS_ABOVE_BOTTOM = 40;
    /** Height of one status row (the air bubbles move the arrows up by this). */
    private static final int AIR_ROW = 10;
    /** Arrow colours: outline, light, tip, dark – full, empty and exhausted. */
    private static final int[] FULL = {0xF0142238, 0xFFF2F8FF, 0xFFB4D6FF, 0xFF3F86E0};
    private static final int[] EMPTY = {0xA0142238, 0x55C8D8F0, 0x55A0B8D8, 0x55607898};
    private static final int[] TIRED = {0xF0381410, 0xFFFFD8D0, 0xFFFF8C7C, 0xFFD83A2C};

    static CombatConfig.StaminaDisplay style() {
        return TrueCombat.config().staminaDisplay();
    }

    /** Width of the display in the current style. */
    public static int width() {
        return switch (style()) {
            case WHEEL -> SIZE;
            case BAR -> barWidth(StaminaClient.max());
            case TILES -> (tiles() - 1) * TILE_STEP + TILE_WIDTH;
        };
    }

    /** Height of the display in the current style. */
    public static int height() {
        return switch (style()) {
            case WHEEL -> SIZE;
            case BAR -> BAR_HEIGHT;
            case TILES -> TILE_HEIGHT;
        };
    }

    private static int barWidth(float points) {
        return Math.max(1, Math.round(points * BAR_PIXELS_PER_POINT));
    }

    private static int tiles() {
        return Math.clamp((int) Math.ceil(StaminaClient.max() / POINTS_PER_TILE - 0.01F), 1, MAX_TILES);
    }

    /** Draws the display in the current style with its top-left corner at ({@code x}, {@code y}). */
    public static void draw(GuiGraphicsExtractor graphics, int x, int y) {
        switch (style()) {
            case WHEEL -> drawWheel(graphics, x, y);
            case BAR -> drawBar(graphics, x, y);
            case TILES -> drawTiles(graphics, x, y);
        }
    }

    private static void drawBar(GuiGraphicsExtractor graphics, int x, int y) {
        int width = barWidth(StaminaClient.max());
        int filled = Math.min(width, Math.round(Math.max(0.0F, StaminaClient.stamina()) * BAR_PIXELS_PER_POINT));
        graphics.fill(x, y, x + width, y + BAR_HEIGHT, TRACK_COLOR);
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + BAR_HEIGHT, StaminaClient.exhausted() ? EXHAUSTED_COLOR : FILL_COLOR);
        }
    }

    private static void drawTiles(GuiGraphicsExtractor graphics, int x, int y) {
        float max = StaminaClient.max();
        float stamina = Math.clamp(StaminaClient.stamina(), 0.0F, max);
        boolean tired = StaminaClient.exhausted();
        if (max != tilesMax || stamina != tilesStamina || tired != tilesTired) {
            computeTileRuns(max, stamina, tired);
        }
        for (int run = 0; run < tileRunCount; run += 4) {
            int row = TILE_RUNS[run];
            graphics.fill(x + TILE_RUNS[run + 1], y + row, x + TILE_RUNS[run + 2], y + row + 1, TILE_RUNS[run + 3]);
        }
    }

    /** Pixel runs of the arrows (row, first column, end column, colour), recomputed only when the stamina changes. */
    private static final int[] TILE_RUNS = new int[4 * MAX_TILES * TILE_HEIGHT * 8];
    private static int tileRunCount;
    private static float tilesMax = -1.0F;
    private static float tilesStamina = -1.0F;
    private static boolean tilesTired;

    private static void computeTileRuns(float max, float stamina, boolean tired) {
        tilesMax = max;
        tilesStamina = stamina;
        tilesTired = tired;
        tileRunCount = 0;
        int count = tiles();
        for (int tile = 0; tile < count; tile++) {
            // Each arrow holds 10 points and fills from left to right; the last one can be cut (e.g. 25 = 2.5 arrows).
            float start = tile * POINTS_PER_TILE;
            int owned = Math.round(Math.clamp((max - start) / POINTS_PER_TILE, 0.0F, 1.0F) * TILE_WIDTH);
            float filled = Math.clamp((stamina - start) / POINTS_PER_TILE, 0.0F, 1.0F) * TILE_WIDTH;
            int left = tile * TILE_STEP;
            for (int row = 0; row < TILE_HEIGHT; row++) {
                int runStart = 0;
                int runColor = 0;
                for (int column = 0; column <= TILE_WIDTH; column++) {
                    int color = 0;
                    if (column < owned) {
                        int part = ".oLMD".indexOf(ARROW[row].charAt(column)) - 1;
                        if (part >= 0) {
                            // The outline of a filled column is the full outline; partly filled arrows split by column.
                            int[] palette = column + 0.5F <= filled ? (tired ? TIRED : FULL) : EMPTY;
                            color = palette[part];
                        }
                    }
                    if (color != runColor) {
                        if (runColor != 0) {
                            TILE_RUNS[tileRunCount++] = row;
                            TILE_RUNS[tileRunCount++] = left + runStart;
                            TILE_RUNS[tileRunCount++] = left + column;
                            TILE_RUNS[tileRunCount++] = runColor;
                        }
                        runStart = column;
                        runColor = color;
                    }
                }
            }
        }
    }

    /** Draws the wheel with its top-left corner at ({@code x}, {@code y}). */
    private static void drawWheel(GuiGraphicsExtractor graphics, int x, int y) {
        float owned = Math.clamp(StaminaClient.max() / StaminaState.WHEEL, 0.0F, 1.0F);
        float filled = Math.clamp(StaminaClient.stamina() / StaminaState.WHEEL, 0.0F, owned);
        int fill = StaminaClient.exhausted() ? EXHAUSTED_COLOR : FILL_COLOR;
        if (owned != cachedOwned || filled != cachedFilled || fill != cachedFill) {
            computeRuns(owned, filled, fill);
        }
        for (int run = 0; run < runCount; run += 4) {
            int row = RUNS[run];
            graphics.fill(x + RUNS[run + 1], y + row, x + RUNS[run + 2], y + row + 1, RUNS[run + 3]);
        }
    }

    private static void computeRuns(float owned, float filled, int fill) {
        cachedOwned = owned;
        cachedFilled = filled;
        cachedFill = fill;
        runCount = 0;
        for (int row = 0; row < SIZE; row++) {
            int runStart = 0;
            int runColor = NONE;
            for (int column = 0; column <= SIZE; column++) {
                int color = column == SIZE ? NONE : colorAt(column, row, owned, filled, fill);
                if (color != runColor) {
                    if (runColor != NONE) {
                        RUNS[runCount++] = row;
                        RUNS[runCount++] = runStart;
                        RUNS[runCount++] = column;
                        RUNS[runCount++] = runColor;
                    }
                    runStart = column;
                    runColor = color;
                }
            }
        }
    }

    /** Colour of one pixel of the ring ({@code NONE} outside the ring or beyond the player's part of the wheel). */
    static int colorAt(int column, int row, float owned, float filled, int fill) {
        float dx = column + 0.5F - RADIUS;
        float dy = row + 0.5F - RADIUS;
        float distance = (float) Math.sqrt(dx * dx + dy * dy);
        if (distance > RADIUS || distance < INNER_RADIUS) {
            return NONE;
        }
        // Clockwise from the top, 0..1.
        float turn = (float) (Math.atan2(dx, -dy) / (2.0 * Math.PI));
        if (turn < 0.0F) {
            turn += 1.0F;
        }
        if (turn >= owned) {
            return NONE;
        }
        return turn < filled ? fill : TRACK_COLOR;
    }

    /** Frame times of this element while a benchmark records (client game test), otherwise {@code null}. */
    private static long[] recording;
    private static int recorded;

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        long start = recording != null ? System.nanoTime() : 0;
        Minecraft minecraft = Minecraft.getInstance();
        if (TRUE_HUD || minecraft.gui.hud.isHidden() || !hasContent(minecraft)) {
            return;
        }
        if (style() == CombatConfig.StaminaDisplay.WHEEL) {
            draw(graphics, graphics.guiWidth() / 2 + OFFSET_X - RADIUS, graphics.guiHeight() / 2 + OFFSET_Y - RADIUS);
        } else if (style() == CombatConfig.StaminaDisplay.TILES) {
            int y = graphics.guiHeight() - ARROWS_ABOVE_BOTTOM - TILE_HEIGHT;
            if (minecraft.player.isEyeInFluid(net.minecraft.tags.FluidTags.WATER)
                    || minecraft.player.getAirSupply() < minecraft.player.getMaxAirSupply()) {
                y -= AIR_ROW; // the air bubbles take this row above the hunger bar
            }
            draw(graphics, graphics.guiWidth() / 2 + ARROWS_CENTRE_X - width() / 2, y);
        } else {
            draw(graphics, (graphics.guiWidth() - width()) / 2, graphics.guiHeight() / 2 + BELOW_CROSSHAIR);
        }
        if (recording != null && recorded < recording.length) {
            recording[recorded++] = System.nanoTime() - start;
        }
    }

    /** Starts recording the time of up to {@code frames} drawn frames (client game test benchmark). */
    public static void startRecording(int frames) {
        recorded = 0;
        recording = new long[frames];
    }

    /** Stops recording and returns the recorded frame times in nanoseconds. */
    public static long[] stopRecording() {
        long[] result = java.util.Arrays.copyOf(recording, recorded);
        recording = null;
        return result;
    }

    /** Whether this element draws itself (false when True HUD shows the module instead); for the client game test. */
    public static boolean drawsItself() {
        return !TRUE_HUD;
    }
}
