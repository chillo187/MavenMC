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
 * The stamina display in one of three styles (setting "Stamina display"): arrows (default, one per roll of
 * {@link StaminaState#ROLL_COST} points, with the roll key next to them), a bar or the wheel.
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
        if (style() == CombatConfig.StaminaDisplay.TILES && (minecraft.gameMode == null || !minecraft.gameMode.canHurtPlayer())) {
            return false; // the arrows sit in the status bar row: only where the survival bars are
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
    /** Arrows: one per roll ({@link StaminaState#ROLL_COST} points), five on a full wheel (owner decision 2026-12-08). */
    static final float POINTS_PER_TILE = StaminaState.ROLL_COST;
    /**
     * Chevron sprite after the owner's reference (2026-12-09): a thick arrow with a dark outline, no tile behind it.
     * 'o' outline, 'L' highlight, 'B' upper arm, 'M' tip, 'D' lower arm.
     */
    private static final String[] ARROW = {
            "oooooo......",
            "oLLLLLo.....",
            ".oLBBBBo....",
            "..oBBBBBo...",
            "...oBBBBBo..",
            "....oBBBBBo.",
            ".....oMMMMMo",
            ".....oMMMMMo",
            "....oDDDDDo.",
            "...oDDDDDo..",
            "..oDDDDDo...",
            ".oDDDDDo....",
            "oDDDDDo.....",
            "oooooo......"
    };
    private static final int TILE_WIDTH = 12;
    private static final int TILE_HEIGHT = 14;
    /** Horizontal step from one arrow to the next (1 pixel gap). */
    private static final int TILE_STEP = 13;
    /** The roll key cap: 12 x 12 pixels with a black rim, vertically centred on the arrows. */
    private static final int KEY_HEIGHT = 12;
    private static final int MAX_TILES = 5;
    /** Gap between the roll key and the arrows. */
    private static final int KEY_GAP = 2;
    /** Arrows: centred over the hunger bar (its middle is 50 pixels right of the screen centre)... */
    static final int ARROWS_CENTRE_X = 50;
    /** ...in the row of the armor bar (its bottom is 40 pixels above the screen bottom). */
    static final int ARROWS_ABOVE_BOTTOM = 40;
    /** Height of one status row (the air bubbles move the arrows up by this). */
    private static final int AIR_ROW = 10;
    private static final int EXHAUSTED_RGB = 0xD83A2C;
    /** Ticks an arrow lights up after it became full. */
    private static final int FLASH_TICKS = 6;
    private static final int[] FLASH = new int[MAX_TILES];
    /** Full arrows at the last tick (-1: unknown, e.g. just joined). */
    private static int lastFull = -1;

    static CombatConfig.StaminaDisplay style() {
        return TrueCombat.config().staminaDisplay();
    }

    /** Width of the display in the current style. */
    public static int width() {
        return switch (style()) {
            case WHEEL -> SIZE;
            case BAR -> barWidth(StaminaClient.max());
            case TILES -> arrowsWidth() + keyWidth();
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

    private static int arrowsWidth() {
        return (tiles() - 1) * TILE_STEP + TILE_WIDTH;
    }

    /** Width of the roll key with its gap, 0 when it is not shown. */
    private static int keyWidth() {
        return TrueCombat.config().keyHint() ? Math.max(KEY_HEIGHT, Minecraft.getInstance().font.width(keyLabel()) + 6) + KEY_GAP : 0;
    }

    /** Short name of the roll key: "E", "Alt", "4" (the last word of longer names, at most three characters). */
    static String keyLabel() {
        String name = TrueCombatClient.ROLL_KEY.getTranslatedKeyMessage().getString().trim();
        if (name.length() > 3) {
            int space = name.lastIndexOf(' ');
            name = space >= 0 && name.length() - space - 1 <= 4 ? name.substring(space + 1) : name;
        }
        return name.length() > 3 ? name.substring(0, 3) : name;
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
        int key = keyWidth();
        boolean keyLeft = TrueCombat.config().keyHintSide() == CombatConfig.KeyHintSide.LEFT;
        if (key > 0) {
            drawKey(graphics, keyLeft ? x : x + arrowsWidth() + KEY_GAP, y, key - KEY_GAP);
        }
        int arrowsX = key > 0 && keyLeft ? x + key : x;
        float max = StaminaClient.max();
        float stamina = Math.clamp(StaminaClient.stamina(), 0.0F, max);
        boolean tired = StaminaClient.exhausted();
        int rgb = TrueCombat.config().arrowRgb();
        int flashMask = 0;
        for (int i = 0; i < MAX_TILES; i++) {
            flashMask |= FLASH[i] > 0 ? 1 << i : 0;
        }
        if (max != tilesMax || stamina != tilesStamina || tired != tilesTired || rgb != tilesRgb || flashMask != tilesFlash) {
            computeTileRuns(max, stamina, tired, rgb, flashMask);
        }
        for (int run = 0; run < tileRunCount; run += 4) {
            int row = TILE_RUNS[run];
            graphics.fill(arrowsX + TILE_RUNS[run + 1], y + row, arrowsX + TILE_RUNS[run + 2], y + row + 1, TILE_RUNS[run + 3]);
        }
    }

    /** The roll key as a key cap after the reference: black rim, grey face, darker lower edge, white letter. */
    private static void drawKey(GuiGraphicsExtractor graphics, int x, int y, int width) {
        int top = y + (TILE_HEIGHT - KEY_HEIGHT) / 2;
        int bottom = top + KEY_HEIGHT;
        graphics.fill(x + 1, top, x + width - 1, bottom, 0xFF000000);
        graphics.fill(x, top + 1, x + width, bottom - 1, 0xFF000000);
        graphics.fill(x + 1, top + 1, x + width - 1, bottom - 1, 0xFF3C3C3C);
        graphics.fill(x + 1, top + 1, x + width - 1, bottom - 3, 0xFFAAAAAA);
        Minecraft minecraft = Minecraft.getInstance();
        String label = keyLabel();
        graphics.text(minecraft.font, label, x + (width - minecraft.font.width(label) + 1) / 2, top + 2, 0xFFFFFFFF, true);
    }

    /** Pixel runs of the arrows (row, first column, end column, colour), recomputed only when something changes. */
    private static final int[] TILE_RUNS = new int[4 * MAX_TILES * TILE_HEIGHT * 10];
    private static int tileRunCount;
    private static float tilesMax = -1.0F;
    private static float tilesStamina = -1.0F;
    private static boolean tilesTired;
    private static int tilesRgb = -1;
    private static int tilesFlash = -1;

    private static void computeTileRuns(float max, float stamina, boolean tired, int rgb, int flashMask) {
        tilesMax = max;
        tilesStamina = stamina;
        tilesTired = tired;
        tilesRgb = rgb;
        tilesFlash = flashMask;
        tileRunCount = 0;
        int[] full = palette(tired ? EXHAUSTED_RGB : rgb, false);
        int[] empty = palette(tired ? EXHAUSTED_RGB : rgb, true);
        int[] flash = palette(0xFFFFFF, false);
        int count = tiles();
        for (int tile = 0; tile < count; tile++) {
            // Each arrow holds one roll and fills from left to right. A last arrow the maximum only partly covers
            // (e.g. 50 = 2.5 arrows) is drawn whole but fills only up to the stamina there is (owner 2026-12-09).
            float start = tile * POINTS_PER_TILE;
            int owned = TILE_WIDTH;
            float filled = Math.clamp((stamina - start) / POINTS_PER_TILE, 0.0F, 1.0F) * TILE_WIDTH;
            int[] lit = (flashMask & (1 << tile)) != 0 ? flash : full;
            int left = tile * TILE_STEP;
            for (int row = 0; row < TILE_HEIGHT; row++) {
                int runStart = 0;
                int runColor = 0;
                for (int column = 0; column <= TILE_WIDTH; column++) {
                    int color = 0;
                    if (column < owned && column < ARROW[row].length()) {
                        int part = ".oLBMD".indexOf(ARROW[row].charAt(column)) - 1;
                        if (part >= 0) {
                            color = (column + 0.5F <= filled ? lit : empty)[part];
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

    /**
     * Arrow colours from one base colour: outline, highlight, upper arm, tip, lower arm. An empty arrow keeps its
     * outline and is filled dark (red while exhausted), so it stays visible.
     */
    static int[] palette(int rgb, boolean empty) {
        int outline = 0xFF000000 | mix(rgb, 0x000000, 0.65F);
        if (empty) {
            int dark = 0xB0000000 | mix(rgb, 0x000000, 0.75F);
            return new int[]{outline, dark, dark, dark, dark};
        }
        return new int[]{outline, 0xFF000000 | mix(rgb, 0xFFFFFF, 0.3F), 0xFF000000 | rgb,
                0xFF000000 | mix(rgb, 0x000000, 0.1F), 0xFF000000 | mix(rgb, 0x000000, 0.25F)};
    }

    private static int mix(int rgb, int other, float amount) {
        int r = Math.round(((rgb >> 16) & 0xFF) * (1 - amount) + ((other >> 16) & 0xFF) * amount);
        int g = Math.round(((rgb >> 8) & 0xFF) * (1 - amount) + ((other >> 8) & 0xFF) * amount);
        int b = Math.round((rgb & 0xFF) * (1 - amount) + (other & 0xFF) * amount);
        return (r << 16) | (g << 8) | b;
    }

    /**
     * Once per client tick: an arrow that became full lights up and plays a quiet sound (settings "Flash arrow when
     * full", "Sound when an arrow is full").
     */
    public static void tick(Minecraft minecraft) {
        for (int i = 0; i < MAX_TILES; i++) {
            if (FLASH[i] > 0) {
                FLASH[i]--;
            }
        }
        if (minecraft.player == null || !StaminaClient.used()) {
            lastFull = -1;
            return;
        }
        int full = Math.min(MAX_TILES, (int) ((StaminaClient.stamina() + 0.05F) / POINTS_PER_TILE));
        if (lastFull >= 0 && full > lastFull && !StaminaClient.exhausted()) {
            if (TrueCombat.config().readyFlash()) {
                FLASH[full - 1] = FLASH_TICKS;
            }
            if (TrueCombat.config().readySound() && !minecraft.player.isSpectator()) {
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                        net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(), 1.8F, 0.35F));
            }
        }
        lastFull = full;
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
