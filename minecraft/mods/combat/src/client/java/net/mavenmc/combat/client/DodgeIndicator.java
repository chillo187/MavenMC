package net.mavenmc.combat.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.loader.api.FabricLoader;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.dodge.DodgeCharges;
import net.mavenmc.combat.network.DodgeStatePayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Cooldown display of the dodge roll (spec D11): one small bar per charge just below the crosshair. Full bars
 * are ready, the recharging bar fills up, empty bars wait. No dark box behind it (owner's preference).
 *
 * <p>Always available without True HUD. With True HUD installed, this element steps back and the same drawing
 * runs as the True HUD module {@code true_combat:dodge}, which the player can move and resize in the HUD editor.
 * Draws without creating objects (runs every frame).
 */
public final class DodgeIndicator implements HudElement {
    static final int BAR_WIDTH = 7;
    static final int BAR_HEIGHT = 2;
    static final int GAP = 2;
    /** Distance from the screen centre (crosshair) to the top of the bars. */
    static final int BELOW_CROSSHAIR = 9;
    static final int DEFAULT_READY_COLOR = 0xE6FFFFFF;
    private static final int EMPTY_COLOR = 0x50000000;
    private static final int FILLING_COLOR = 0x99FFFFFF;
    private static final boolean TRUE_HUD = FabricLoader.getInstance().isModLoaded("true_hud");

    /** Width of the stamina bar (as wide as five charge bars). */
    static final int STAMINA_WIDTH = 5 * BAR_WIDTH + 4 * GAP;
    private static final int STAMINA_COLOR_LOW = 0xE6FF5040;

    /** Whether roll charges are shown (rolls cost hunger and use charges). */
    private static boolean showsCharges() {
        DodgeStatePayload rules = DodgeClient.rules();
        return rules != null && rules.enabled() && rules.staminaCost() <= 0.0F;
    }

    /** Whether the display has something to show right now (rules from the server and the display setting). */
    public static boolean hasContent(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.player.isSpectator() || (!showsCharges() && !StaminaClient.used())) {
            return false;
        }
        return switch (TrueCombat.config().cooldownDisplay()) {
            case OFF -> false;
            case ALWAYS -> true;
            case WHILE_RECHARGING -> (showsCharges() && !DodgeClient.charges().isFull(DodgeClient.rules().maxCharges()))
                    || (StaminaClient.used() && StaminaClient.stamina() < StaminaClient.max() - 0.01F);
        };
    }

    /** Width of the bars for the current number of charges (or of the stamina bar). */
    public static int width() {
        DodgeStatePayload rules = DodgeClient.rules();
        int bars = rules == null ? 1 : Math.max(1, rules.maxCharges());
        int charges = showsCharges() ? bars * BAR_WIDTH + (bars - 1) * GAP : 0;
        return Math.max(charges, StaminaClient.used() ? STAMINA_WIDTH : 0);
    }

    public static int height() {
        return showsCharges() && StaminaClient.used() ? 2 * BAR_HEIGHT + GAP : BAR_HEIGHT;
    }

    /** Draws the bars with their top-left corner at ({@code x}, {@code y}). */
    public static void draw(GuiGraphicsExtractor graphics, int x, int y, int readyColor) {
        if (StaminaClient.used()) {
            // Stamina (Epic Fight): one bar, below the roll charges if those are shown too.
            int top = showsCharges() ? y + BAR_HEIGHT + GAP : y;
            int left = x + (width() - STAMINA_WIDTH) / 2;
            float ratio = StaminaClient.max() <= 0.0F ? 0.0F : Math.clamp(StaminaClient.stamina() / StaminaClient.max(), 0.0F, 1.0F);
            int filled = Math.round(STAMINA_WIDTH * ratio);
            graphics.fill(left, top, left + STAMINA_WIDTH, top + BAR_HEIGHT, EMPTY_COLOR);
            if (filled > 0) {
                graphics.fill(left, top, left + filled, top + BAR_HEIGHT, ratio < 0.25F ? STAMINA_COLOR_LOW : readyColor);
            }
        }
        if (!showsCharges()) {
            return;
        }
        DodgeStatePayload rules = DodgeClient.rules();
        x += (width() - (Math.max(1, rules.maxCharges()) * BAR_WIDTH + (Math.max(1, rules.maxCharges()) - 1) * GAP)) / 2;
        DodgeCharges charges = DodgeClient.charges();
        int ready = charges.charges();
        for (int bar = 0; bar < rules.maxCharges(); bar++) {
            int left = x + bar * (BAR_WIDTH + GAP);
            if (bar < ready) {
                graphics.fill(left, y, left + BAR_WIDTH, y + BAR_HEIGHT, readyColor);
                continue;
            }
            graphics.fill(left, y, left + BAR_WIDTH, y + BAR_HEIGHT, EMPTY_COLOR);
            if (bar == ready && rules.rechargeTicks() > 0) {
                int filled = Math.min(BAR_WIDTH, charges.progress() * BAR_WIDTH / rules.rechargeTicks());
                if (filled > 0) {
                    graphics.fill(left, y, left + filled, y + BAR_HEIGHT, FILLING_COLOR);
                }
            }
        }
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
        int x = (graphics.guiWidth() - width()) / 2;
        int y = graphics.guiHeight() / 2 + BELOW_CROSSHAIR;
        draw(graphics, x, y, DEFAULT_READY_COLOR);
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
