package net.mavenmc.combat.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.network.DodgeStatePayload;
import net.mavenmc.combat.stamina.StaminaState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * The stamina display in one of three styles (setting "Stamina display"): the wheel, a bar or one tile per roll.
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
    /** Tiles: a chevron ">" per roll, 5 pixels wide and 7 high, 2 pixels apart. */
    private static final int TILE_WIDTH = 5;
    private static final int TILE_HEIGHT = 7;
    private static final int TILE_GAP = 2;
    private static final int MAX_TILES = 20;

    static CombatConfig.StaminaDisplay style() {
        return TrueCombat.config().staminaDisplay();
    }

    /** Width of the display in the current style. */
    public static int width() {
        return switch (style()) {
            case WHEEL -> SIZE;
            case BAR -> barWidth(StaminaClient.max());
            case TILES -> tiles() * (TILE_WIDTH + TILE_GAP) - TILE_GAP;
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

    /** Stamina one roll costs with the current armor (one tile). */
    private static float tileCost() {
        DodgeStatePayload rules = DodgeClient.rules();
        float cost = rules == null || rules.staminaCost() <= 0.0F ? 10.0F : rules.staminaCost();
        return Math.max(1.0F, cost * StaminaClient.costFactor());
    }

    private static int tiles() {
        return Math.clamp((int) Math.ceil(StaminaClient.max() / tileCost() - 0.01F), 1, MAX_TILES);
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
        float cost = tileCost();
        int fill = StaminaClient.exhausted() ? EXHAUSTED_COLOR : FILL_COLOR;
        float stamina = Math.max(0.0F, StaminaClient.stamina());
        int count = tiles();
        for (int tile = 0; tile < count; tile++) {
            // The last tile can be shorter (a wheel that is not a whole number of rolls): only its part is drawn.
            float tileStart = tile * cost;
            float owned = Math.clamp((StaminaClient.max() - tileStart) / cost, 0.0F, 1.0F);
            float filled = Math.clamp((stamina - tileStart) / cost, 0.0F, 1.0F);
            int left = x + tile * (TILE_WIDTH + TILE_GAP);
            for (int row = 0; row < TILE_HEIGHT; row++) {
                // Chevron ">": two pixels per row, moving right to the middle row and back.
                int column = Math.min(row, TILE_HEIGHT - 1 - row);
                int ownedColumns = Math.round(owned * TILE_WIDTH);
                int filledColumns = filled >= 1.0F ? TILE_WIDTH : (int) (filled * TILE_WIDTH);
                for (int dx = 0; dx < 2; dx++) {
                    int px = column + dx;
                    if (px >= TILE_WIDTH || px >= ownedColumns) {
                        continue;
                    }
                    int color = px < filledColumns ? fill : TRACK_COLOR;
                    graphics.fill(left + px, y + row, left + px + 1, y + row + 1, color);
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
