package net.mavenmc.essentials.client.gameplay;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.GameplaySettings;
import net.mavenmc.essentials.gameplay.ExhaustionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/**
 * AppleSkin-like hunger bar (package G1) and the golden armor bar (package G2), drawn over the vanilla bars at the same
 * places (layout as in vanilla's {@code Hud.extractPlayerHealth}).
 */
public final class FoodHud {
    private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
    private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
    private static final Identifier ARMOR_FULL = Identifier.withDefaultNamespace("hud/armor_full");
    private static final Identifier SATURATION_FULL = TrueEssentials.id("hud/saturation_full");
    private static final Identifier SATURATION_HALF = TrueEssentials.id("hud/saturation_half");
    private static final int GOLD = 0xFFFFC832;
    private static final int ICONS = 10;
    private static final float MAX_EXHAUSTION = 4.0F;
    private static final int BAR_WIDTH = 81;

    private static float exhaustion;
    private static boolean exhaustionKnown;

    private FoodHud() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ExhaustionPayload.TYPE, (payload, context) -> {
            exhaustion = payload.exhaustion();
            exhaustionKnown = true;
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> exhaustionKnown = false);
        HudElementRegistry.attachElementBefore(VanillaHudElements.FOOD_BAR, TrueEssentials.id("exhaustion"), (graphics, delta) -> underlay(graphics));
        HudElementRegistry.attachElementAfter(VanillaHudElements.FOOD_BAR, TrueEssentials.id("saturation"), (graphics, delta) -> overlay(graphics));
        HudElementRegistry.attachElementAfter(VanillaHudElements.ARMOR_BAR, TrueEssentials.id("golden_armor"), (graphics, delta) -> armor(graphics));
    }

    private static GameplaySettings settings() {
        return TrueEssentialsClient.CONFIG.get().gameplay();
    }

    /** The player whose bars vanilla draws now, or null (creative, spectator, riding something with hearts). */
    private static Player survivalPlayer(boolean food) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!(minecraft.getCameraEntity() instanceof Player player) || player.getAbilities().invulnerable) {
            return null;
        }
        if (food && player.getVehicle() instanceof LivingEntity) {
            return null;
        }
        return player;
    }

    private static void underlay(GuiGraphicsExtractor graphics) {
        Player player = survivalPlayer(true);
        if (player == null || !settings().exhaustionOverlay() || !exhaustionKnown) {
            return;
        }
        int width = Math.round(BAR_WIDTH * Mth.clamp(exhaustion / MAX_EXHAUSTION, 0.0F, 1.0F));
        int right = graphics.guiWidth() / 2 + 91;
        int top = graphics.guiHeight() - 39;
        graphics.fill(right - width, top, right, top + 9, 0x60FFFFFF);
    }

    private static void overlay(GuiGraphicsExtractor graphics) {
        Player player = survivalPlayer(true);
        if (player == null) {
            return;
        }
        GameplaySettings settings = settings();
        FoodData food = player.getFoodData();
        float saturation = food.getSaturationLevel();
        int level = food.getFoodLevel();
        FoodProperties held = heldFood(player);
        int right = graphics.guiWidth() / 2 + 91;
        int top = graphics.guiHeight() - 39;
        // Flashing preview of what the held food gives, as AppleSkin does.
        float flash = 0.5F + 0.5F * Mth.sin(System.currentTimeMillis() % 2000L / 2000.0F * Mth.TWO_PI);
        int alpha = Math.round(80 + 140 * flash) << 24;
        int newLevel = level;
        float newSaturation = saturation;
        if (settings.foodPreview() && held != null && (player.getFoodData().needsFood() || held.canAlwaysEat())) {
            newLevel = Math.min(20, level + held.nutrition());
            newSaturation = Math.min(newLevel, saturation + held.saturation());
            icons(graphics, right, top, level, newLevel, FOOD_FULL, FOOD_HALF, alpha | 0xFFFFFF);
        }
        if (settings.saturationOverlay()) {
            icons(graphics, right, top, 0, Mth.ceil(saturation), SATURATION_FULL, SATURATION_HALF, 0xFFFFFFFF);
            if (newSaturation > saturation) {
                icons(graphics, right, top, Mth.ceil(saturation), Mth.ceil(newSaturation), SATURATION_FULL, SATURATION_HALF, alpha | 0xFFFFFF);
            }
        }
    }

    /** Icons for the half points from {@code from} to {@code to}, from the right like the hunger bar. */
    private static void icons(GuiGraphicsExtractor graphics, int right, int top, int from, int to, Identifier full, Identifier half, int color) {
        for (int i = 0; i < ICONS; i++) {
            int low = i * 2;
            if (low + 1 <= from || low >= to) {
                continue;
            }
            int x = right - i * 8 - 9;
            boolean whole = low + 2 <= to && low >= from;
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, whole ? full : half, x, top, 9, 9, color);
        }
    }

    private static FoodProperties heldFood(Player player) {
        for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food != null) {
                return food;
            }
        }
        return null;
    }

    /** Armor above 20: gold icons over the armor bar (package G2), as AppleSkin's saturation over the hunger bar. */
    private static void armor(GuiGraphicsExtractor graphics) {
        Player player = survivalPlayer(false);
        int armor = player == null ? 0 : player.getArmorValue() - 20;
        if (armor <= 0 || !settings().goldenArmor()) {
            return;
        }
        int health = Mth.ceil(Math.max((float) player.getAttributeValue(Attributes.MAX_HEALTH), player.getHealth())
                + player.getAbsorptionAmount());
        int rows = Mth.ceil(health / 2.0F / 10.0F);
        int rowHeight = Math.max(10 - (rows - 2), 3);
        int left = graphics.guiWidth() / 2 - 91;
        int y = graphics.guiHeight() - 39 - (rows - 1) * rowHeight - 10;
        for (int i = 0; i < ICONS; i++) {
            int x = left + i * 8;
            if (i * 2 + 1 < armor) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARMOR_FULL, x, y, 9, 9, GOLD);
            } else if (i * 2 + 1 == armor) {
                // Left half of a full icon: the vanilla icon below stays visible on the right.
                graphics.enableScissor(x, y, x + 5, y + 9);
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARMOR_FULL, x, y, 9, 9, GOLD);
                graphics.disableScissor();
            }
        }
    }
}
