package net.mavenmc.essentials.client.food;

import java.util.Random;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.client.gameplay.BarDisplays;
import net.mavenmc.essentials.config.GameplaySettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;

/**
 * Food values on the HUD (package G1, port of AppleSkin's HUDOverlayHandler): exhaustion bar behind the hunger bar,
 * saturation over it, and – while holding food – the hunger, saturation and health it restores, flashing. Called by
 * {@code HudMixin} from vanilla's own food and heart drawing, so the icons sit exactly on vanilla's (shaking included).
 */
public final class FoodHud {
    static final Identifier ICONS = TrueEssentials.id("textures/gui/food_icons.png");
    private static final Identifier FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty");
    private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
    private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
    private static final Identifier FOOD_EMPTY_HUNGER = Identifier.withDefaultNamespace("hud/food_empty_hunger");
    private static final Identifier FOOD_HALF_HUNGER = Identifier.withDefaultNamespace("hud/food_half_hunger");
    private static final Identifier FOOD_FULL_HUNGER = Identifier.withDefaultNamespace("hud/food_full_hunger");
    private static final Identifier HEART_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container");
    private static final Identifier HEART_HARDCORE_CONTAINER = Identifier.withDefaultNamespace("hud/heart/container_hardcore");
    private static final Identifier HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full");
    private static final Identifier HEART_HARDCORE_FULL = Identifier.withDefaultNamespace("hud/heart/hardcore_full");
    private static final Identifier HEART_HALF = Identifier.withDefaultNamespace("hud/heart/half");
    private static final Identifier HEART_HARDCORE_HALF = Identifier.withDefaultNamespace("hud/heart/hardcore_half");
    private static final int ICON = 9;
    private static final int FOOD_BARS = 10;
    private static final int HEALTH_BARS_PER_ROW = 10;

    private static float unclampedFlashAlpha;
    private static float flashAlpha;
    private static byte alphaDir = 1;

    private static final Offsets OFFSETS = new Offsets();
    private static int heldFoodTick = -1;
    private static FoodValues.Food heldFood;

    private FoodHud() {
    }

    private static GameplaySettings settings() {
        return TrueEssentialsClient.CONFIG.get().gameplay();
    }

    static int argb(float r, float g, float b, float a) {
        return Mth.floor(a * 255.0F) << 24 | Mth.floor(r * 255.0F) << 16 | Mth.floor(g * 255.0F) << 8 | Mth.floor(b * 255.0F);
    }

    private static int white(float alpha) {
        return argb(1.0F, 1.0F, 1.0F, alpha);
    }

    // ---------------------------------------------------------------- hooks (HudMixin)

    /** Before vanilla draws the hunger bar: the exhaustion bar behind it. */
    public static void beforeFood(GuiGraphicsExtractor graphics, Player player, int top, int right) {
        if (!settings().exhaustionOverlay()) {
            return;
        }
        float ratio = Math.min(1, Math.max(0, FoodClient.exhaustion(player) / FoodValues.MAX_EXHAUSTION));
        int width = (int) (ratio * 81);
        graphics.blit(RenderPipelines.GUI_TEXTURED, ICONS, right - width, top, 81 - width, 18, width, ICON, 256, 256, white(0.75F));
    }

    /** After vanilla drew the hunger bar: saturation, and what the held food restores. */
    public static void afterFood(GuiGraphicsExtractor graphics, Player player, int top, int right) {
        GameplaySettings settings = settings();
        if (!settings.foodPreview() && !settings.saturationOverlay() && !settings.healthPreview()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        int ticks = minecraft.gui.hud.getGuiTicks();
        FoodData stats = player.getFoodData();
        if (settings.saturationOverlay()) {
            drawSaturation(graphics, player, 0, stats.getSaturationLevel(), right, top, 1.0F, ticks);
        }
        FoodValues.Food food = heldFood(ticks, player);
        if (food == null) {
            resetFlash();
            return;
        }
        if (settings.foodPreview()) {
            int hunger = food.food().nutrition();
            float saturationIncrement = food.food().saturation();
            drawHunger(graphics, player, hunger, stats.getFoodLevel(), right, top, flashAlpha, FoodValues.isRotten(food.consumable()), ticks);
            int newFood = stats.getFoodLevel() + hunger;
            float newSaturation = stats.getSaturationLevel() + saturationIncrement;
            if (settings.saturationOverlay()) {
                float gained = newSaturation > newFood ? newFood - stats.getSaturationLevel() : saturationIncrement;
                drawSaturation(graphics, player, gained, stats.getSaturationLevel(), right, top, flashAlpha, ticks);
            }
        }
    }

    /** After vanilla drew the hearts: the health the held food restores. */
    public static void afterHearts(GuiGraphicsExtractor graphics, Player player, int left, int top) {
        GameplaySettings settings = settings();
        if (!settings.foodPreview() && !settings.saturationOverlay() && !settings.healthPreview()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        int ticks = minecraft.gui.hud.getGuiTicks();
        FoodValues.Food food = heldFood(ticks, player);
        if (food == null) {
            resetFlash();
            return;
        }
        if (!showEstimatedHealth(player, ticks)) {
            return;
        }
        float current = player.getHealth();
        float modified = Math.min(current + FoodValues.estimatedHealthIncrement(player, food), player.getMaxHealth());
        // Hearts above 20 (package G2) may show only one row: the preview follows the visible row.
        float shownCurrent = BarDisplays.shownHealth(player, current);
        float shownModified = BarDisplays.shownHealth(player, modified);
        if (shownCurrent < shownModified) {
            drawHealth(graphics, player, shownCurrent, shownModified, left, top, flashAlpha, ticks);
        }
    }

    // ---------------------------------------------------------------- drawing

    private static void drawSaturation(GuiGraphicsExtractor graphics, Player player, float gained, float level, int right, int top, float alpha,
                                       int ticks) {
        if (level + gained < 0) {
            return;
        }
        float modified = Math.max(0, Math.min(level + gained, 20));
        int start = gained != 0 ? (int) Math.max(level / 2.0F, 0) : 0;
        int end = (int) Math.ceil(modified / 2.0F);
        int[][] offsets = OFFSETS.food(ticks, player);
        for (int i = start; i < end; ++i) {
            int x = right + (i < offsets.length ? offsets[i][0] : 0);
            int y = top + (i < offsets.length ? offsets[i][1] : 0);
            float bar = modified / 2.0F - i;
            int u = bar >= 1 ? 3 * ICON : bar > .5 ? 2 * ICON : bar > .25 ? ICON : 0;
            graphics.blit(RenderPipelines.GUI_TEXTURED, ICONS, x, y, u, 0, ICON, ICON, 256, 256, white(alpha));
        }
    }

    private static void drawHunger(GuiGraphicsExtractor graphics, Player player, int restored, int level, int right, int top, float alpha,
                                   boolean rotten, int ticks) {
        if (restored <= 0) {
            return;
        }
        int modified = Math.max(0, Math.min(20, level + restored));
        int start = Math.max(0, level / 2);
        int end = (int) Math.ceil(modified / 2.0F);
        int[][] offsets = OFFSETS.food(ticks, player);
        for (int i = start; i < end; ++i) {
            int x = right + (i < offsets.length ? offsets[i][0] : 0);
            int y = top + (i < offsets.length ? offsets[i][1] : 0);
            // very faint background
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, rotten ? FOOD_EMPTY_HUNGER : FOOD_EMPTY, x, y, ICON, ICON, white(alpha * 0.25F));
            boolean half = i * 2 + 1 == modified;
            Identifier icon = half ? (rotten ? FOOD_HALF_HUNGER : FOOD_HALF) : (rotten ? FOOD_FULL_HUNGER : FOOD_FULL);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon, x, y, ICON, ICON, white(alpha));
        }
    }

    private static void drawHealth(GuiGraphicsExtractor graphics, Player player, float health, float modifiedHealth, int left, int top,
                                   float alpha, int ticks) {
        int fixedModifiedHealth = (int) Math.ceil(modifiedHealth);
        boolean hardcore = player.level().getLevelData().isHardcore();
        int start = (int) Math.max(0, Math.ceil(health) / 2.0F);
        int end = (int) Math.max(0, Math.ceil(modifiedHealth / 2.0F));
        int[][] offsets = OFFSETS.health(ticks, player);
        for (int i = start; i < end; ++i) {
            if (i >= offsets.length) {
                break;
            }
            int x = left + offsets[i][0];
            int y = top + offsets[i][1];
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, hardcore ? HEART_HARDCORE_CONTAINER : HEART_CONTAINER, x, y, ICON, ICON,
                    white(alpha * 0.25F));
            boolean half = i * 2 + 1 == fixedModifiedHealth;
            Identifier icon = half ? (hardcore ? HEART_HARDCORE_HALF : HEART_HALF) : (hardcore ? HEART_HARDCORE_FULL : HEART_FULL);
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, icon, x, y, ICON, ICON, white(alpha));
        }
    }

    // ---------------------------------------------------------------- state

    /** Client tick: the flashing goes up and down between -0.5 and 1.5 (shown clamped to 0..max). */
    static void clientTick() {
        unclampedFlashAlpha += alphaDir * 0.125F;
        if (unclampedFlashAlpha >= 1.5F) {
            alphaDir = -1;
        } else if (unclampedFlashAlpha <= -0.5F) {
            alphaDir = 1;
        }
        flashAlpha = Math.max(0F, Math.min(1F, unclampedFlashAlpha)) * Math.max(0F, Math.min(1F, settings().flashAlpha() / 100.0F));
    }

    private static void resetFlash() {
        unclampedFlashAlpha = 0;
        flashAlpha = 0;
        alphaDir = 1;
    }

    private static boolean showEstimatedHealth(Player player, int ticks) {
        if (!settings().healthPreview() || OFFSETS.health(ticks, player).length == 0) {
            return false;
        }
        // Peaceful regenerates faster; with other changes to health the estimate would only confuse.
        if (player.level().getDifficulty() == Difficulty.PEACEFUL || player.getFoodData().getFoodLevel() >= 18) {
            return false;
        }
        return !player.hasEffect(MobEffects.POISON) && !player.hasEffect(MobEffects.WITHER) && !player.hasEffect(MobEffects.REGENERATION);
    }

    /** The food in the main hand (or off-hand) that can be eaten now, once per GUI tick. */
    private static FoodValues.Food heldFood(int ticks, Player player) {
        if (ticks != heldFoodTick) {
            heldFoodTick = ticks;
            ItemStack held = player.getMainHandItem();
            FoodValues.Food food = FoodValues.query(held);
            boolean canConsume = food != null && FoodValues.canConsume(player, food.food());
            if (settings().foodPreviewOffhand() && !canConsume) {
                held = player.getOffhandItem();
                food = FoodValues.query(held);
                canConsume = food != null && FoodValues.canConsume(player, food.food());
            }
            heldFood = !held.isEmpty() && canConsume ? food : null;
        }
        return heldFood;
    }

    /**
     * Icon offsets of the hunger and health bars with vanilla's shaking: generated together with vanilla's random seed,
     * because the hearts' random numbers decide the hunger icons' ones.
     */
    private static final class Offsets {
        private final Random random = new Random();
        private int[][] food = new int[FOOD_BARS][2];
        private int[][] health = new int[0][2];
        private int lastTick = -1;

        int[][] food(int ticks, Player player) {
            generate(ticks, player);
            return this.food;
        }

        int[][] health(int ticks, Player player) {
            generate(ticks, player);
            return this.health;
        }

        private void generate(int ticks, Player player) {
            if (ticks == this.lastTick) {
                return;
            }
            this.lastTick = ticks;
            float maxHealth = BarDisplays.maxHealth(player, player.getMaxHealth());
            float absorption = (float) Math.ceil(player.getAbsorptionAmount());
            int healthBars = (int) Math.ceil((maxHealth + absorption) / 2.0F);
            // Vanilla hides hearts for absurd values; no offsets for thousands of hearts either.
            if (healthBars < 0 || healthBars > 1000) {
                healthBars = 0;
            }
            int healthRows = (int) Math.ceil((float) healthBars / HEALTH_BARS_PER_ROW);
            int rowHeight = Math.max(10 - (healthRows - 2), 3);
            boolean shakeHealth = false;
            boolean shakeFood = false;
            if (settings().hudAnimations()) {
                FoodData stats = player.getFoodData();
                shakeFood = stats.getSaturationLevel() <= 0.0F && ticks % (stats.getFoodLevel() * 3 + 1) == 0;
                shakeHealth = Math.ceil(player.getHealth()) <= 4;
            }
            this.random.setSeed(ticks * 312871L);
            if (this.health.length != healthBars) {
                this.health = new int[healthBars][2];
            }
            for (int i = healthBars - 1; i >= 0; --i) {
                int row = (int) Math.ceil((float) (i + 1) / HEALTH_BARS_PER_ROW) - 1;
                this.health[i][0] = i % HEALTH_BARS_PER_ROW * 8;
                this.health[i][1] = -(row * rowHeight) + (shakeHealth ? this.random.nextInt(2) : 0);
            }
            for (int i = 0; i < FOOD_BARS; ++i) {
                this.food[i][0] = -(i * 8) - 9;
                this.food[i][1] = shakeFood ? this.random.nextInt(3) - 1 : 0;
            }
        }
    }
}
