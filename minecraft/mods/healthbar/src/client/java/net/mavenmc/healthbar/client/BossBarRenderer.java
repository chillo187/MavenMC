package net.mavenmc.healthbar.client;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.mavenmc.healthbar.bar.HealthText;
import net.mavenmc.healthbar.client.mixin.BossHealthOverlayAccessor;
import net.mavenmc.healthbar.config.HealthBarConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Boss bars (HB3, spec 4.3): a pure True HealthBar feature (owner decision Q9). Replaces the vanilla boss bar HUD
 * element and draws the same bars with the vanilla sprites (referenced by id), plus size, height and an optional
 * health text. With the default settings it looks exactly like vanilla.
 */
public final class BossBarRenderer {
    public static final int BAR_WIDTH = 182;
    public static final int BAR_HEIGHT = 5;
    /** Distance between two boss bars at 100 % (vanilla). */
    private static final int STEP = 19;
    private static final int TOP = 12;

    private BossBarRenderer() {
    }

    static void register() {
        HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, vanilla -> (HudElement) (graphics, delta) ->
                extract(graphics, vanilla, delta));
    }

    private static void extract(GuiGraphicsExtractor graphics, HudElement vanilla, net.minecraft.client.DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        Map<UUID, LerpingBossEvent> events = ((BossHealthOverlayAccessor) minecraft.gui.hud.getBossOverlay()).trueHealthbar$events();
        if (events.isEmpty()) {
            return;
        }
        HealthBarConfig config = TrueHealthBarClient.config();
        graphics.nextStratum();
        float scale = config.bossScale() / 100.0F;
        int center = graphics.guiWidth() / 2;
        float y = TOP + config.bossOffsetY();
        for (LerpingBossEvent event : events.values()) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(center, y);
            graphics.pose().scale(scale, scale);
            drawBar(graphics, minecraft.font, event.getName(), event.getColor(), event.getOverlay(), event.getProgress(),
                    text(minecraft, event, config), config.bossName());
            graphics.pose().popMatrix();
            y += STEP * scale;
            if (y >= graphics.guiHeight() / 3.0F) {
                break;
            }
        }
    }

    /** Health text of a boss bar: percent from the bar, value from the boss entity when it can be found. */
    static String text(Minecraft minecraft, BossEvent event, HealthBarConfig config) {
        return switch (config.bossText()) {
            case NONE -> "";
            case PERCENT -> Math.round(event.getProgress() * 100.0F) + "%";
            case VALUE -> {
                LivingEntity boss = findBoss(minecraft, event.getName().getString());
                yield boss == null ? Math.round(event.getProgress() * 100.0F) + "%"
                        : HealthText.format(boss.getHealth(), boss.getMaxHealth(), HealthText.Mode.VALUE);
            }
        };
    }

    /** The boss entity of a bar: the nearest living entity with the bar's name (Wither, Ender Dragon, modded bosses). */
    static LivingEntity findBoss(Minecraft minecraft, String name) {
        if (minecraft.level == null || minecraft.player == null) {
            return null;
        }
        LivingEntity best = null;
        double bestDistance = 256.0 * 256.0;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity living && !(living == minecraft.player)
                    && living.getDisplayName().getString().equals(name)) {
                double distance = living.distanceToSqr(minecraft.player);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = living;
                }
            }
        }
        return best;
    }

    /** One vanilla-style boss bar centred on x = 0, bar top at y = 0 (also used by the settings preview). */
    static void drawBar(GuiGraphicsExtractor graphics, Font font, Component name, BossEvent.BossBarColor color,
                        BossEvent.BossBarOverlay overlay, float progress, String text, boolean showName) {
        int left = -BAR_WIDTH / 2;
        String colorName = color.getName().toLowerCase(Locale.ROOT);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(colorName + "_background"), left, 0, BAR_WIDTH, BAR_HEIGHT);
        String notches = notches(overlay);
        if (notches != null) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(notches + "_background"), left, 0, BAR_WIDTH, BAR_HEIGHT);
        }
        int width = Math.round(Math.clamp(progress, 0.0F, 1.0F) * BAR_WIDTH);
        if (width > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(colorName + "_progress"), BAR_WIDTH, BAR_HEIGHT, 0, 0,
                    left, 0, width, BAR_HEIGHT);
            if (notches != null) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(notches + "_progress"), BAR_WIDTH, BAR_HEIGHT, 0, 0,
                        left, 0, width, BAR_HEIGHT);
            }
        }
        if (showName) {
            graphics.text(font, name, -font.width(name) / 2, -9, 0xFFFFFFFF, true);
        }
        if (!text.isEmpty()) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(0.0F, BAR_HEIGHT + 1.0F);
            graphics.pose().scale(0.75F, 0.75F);
            graphics.text(font, text, -font.width(text) / 2, 0, 0xFFFFFFFF, true);
            graphics.pose().popMatrix();
        }
    }

    private static String notches(BossEvent.BossBarOverlay overlay) {
        return switch (overlay) {
            case PROGRESS -> null;
            case NOTCHED_6 -> "notched_6";
            case NOTCHED_10 -> "notched_10";
            case NOTCHED_12 -> "notched_12";
            case NOTCHED_20 -> "notched_20";
        };
    }

    private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath("minecraft", "boss_bar/" + name);
    }
}
