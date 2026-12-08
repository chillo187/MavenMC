package net.mavenmc.healthbar.client;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.mavenmc.healthbar.bar.BossStyle;
import net.mavenmc.healthbar.bar.HealthText;
import net.mavenmc.healthbar.client.mixin.BossHealthOverlayAccessor;
import net.mavenmc.healthbar.config.HealthBarConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Boss bars (HB3, spec 4.3): a pure True HealthBar feature (owner decision Q9). Replaces the vanilla boss bar HUD
 * element and draws the same bars with the vanilla sprites (referenced by id), plus size, height and an optional
 * health text. With the default settings it looks exactly like vanilla.
 */
public final class BossBarRenderer {
    public static final int BAR_WIDTH = 182;
    public static final int BAR_HEIGHT = 5;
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
        BossStyle style = config.bossStyle();
        // Tall frames start lower so their name stays on screen (vanilla and EEEAB keep y = 12).
        float y = Math.max(TOP, 1 - style.nameY() * scale) + config.bossOffsetY();
        for (LerpingBossEvent event : events.values()) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(center, y);
            graphics.pose().scale(scale, scale);
            LivingEntity boss = config.bossHead() ? findBoss(minecraft, event.getName().getString()) : null;
            String text = text(minecraft, event, config);
            drawBar(graphics, minecraft.font, style, event.getName(), event.getColor(), event.getOverlay(),
                    event.getProgress(), text, config.bossName(), boss != null);
            graphics.pose().popMatrix();
            if (boss != null) {
                drawHead(graphics, boss, style, center, y + style.headY() * scale, scale);
            }
            y += style.step(!text.isEmpty(), boss != null) * scale;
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

    /** One boss bar in the chosen style, centred on x = 0, bar top at y = 0 (also used by the settings preview). */
    static void drawBar(GuiGraphicsExtractor graphics, Font font, BossStyle style, Component name,
                        BossEvent.BossBarColor color, BossEvent.BossBarOverlay overlay, float progress, String text,
                        boolean showName, boolean head) {
        float clamped = Math.clamp(progress, 0.0F, 1.0F);
        switch (style.kind()) {
            case VANILLA -> vanilla(graphics, color, overlay, clamped);
            case BAREBONES -> barebones(graphics, color, clamped);
            case EEEAB -> framed(graphics, style, clamped);
            case SHEET -> sheet(graphics, style, clamped);
        }
        if (showName) {
            int x = -font.width(name) / 2;
            if (style.nameColor() < 0) {
                graphics.text(font, name, x, style.nameY(), 0xFFFFFFFF, true);
            } else {
                // EEEAB draws the plain name string in its own colour.
                graphics.text(font, name.getString(), x, style.nameY(), 0xFF000000 | style.nameColor(), true);
            }
        }
        if (!text.isEmpty()) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(0.0F, style.textY(head));
            graphics.pose().scale(0.75F, 0.75F);
            graphics.text(font, text, -font.width(text) / 2, 0, 0xFFFFFFFF, true);
            graphics.pose().popMatrix();
        }
    }

    private static void vanilla(GuiGraphicsExtractor graphics, BossEvent.BossBarColor color,
                                BossEvent.BossBarOverlay overlay, float progress) {
        int left = -BAR_WIDTH / 2;
        String colorName = color.getName().toLowerCase(Locale.ROOT);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(colorName + "_background"), left, 0, BAR_WIDTH, BAR_HEIGHT);
        String notches = notches(overlay);
        if (notches != null) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(notches + "_background"), left, 0, BAR_WIDTH, BAR_HEIGHT);
        }
        int width = Math.round(progress * BAR_WIDTH);
        if (width > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(colorName + "_progress"), BAR_WIDTH, BAR_HEIGHT, 0, 0,
                    left, 0, width, BAR_HEIGHT);
            if (notches != null) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(notches + "_progress"), BAR_WIDTH, BAR_HEIGHT, 0, 0,
                        left, 0, width, BAR_HEIGHT);
            }
        }
    }

    /** Barebones: 1.18 {@code bars.png} rows (background at colour * 10, progress 5 below), the pack has no notches. */
    private static void barebones(GuiGraphicsExtractor graphics, BossEvent.BossBarColor color, float progress) {
        int left = -BAR_WIDTH / 2;
        int v = color.ordinal() * 10;
        graphics.blit(RenderPipelines.GUI_TEXTURED, BAREBONES, left, 0, 0.0F, v, BAR_WIDTH, BAR_HEIGHT, 256, 256);
        int width = (int) (progress * BAR_WIDTH);
        if (width > 0) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, BAREBONES, left, 0, 0.0F, v + 5, width, BAR_HEIGHT, 256, 256);
        }
    }

    /** EEEAB frames: frame at x - 94, fill texture cut to {@code (int) (189 * progress)} like the original mod. */
    private static void framed(GuiGraphicsExtractor graphics, BossStyle style, float progress) {
        int w = style.textureWidth();
        int h = style.height();
        int left = -w / 2;
        Identifier frame = style == BossStyle.IMMORTAL ? IMMORTAL : NAMELESS_GUARDIAN;
        Identifier fill = style == BossStyle.IMMORTAL ? IMMORTAL_FILL : NAMELESS_GUARDIAN_FILL;
        graphics.blit(RenderPipelines.GUI_TEXTURED, frame, left, style.textureY(), 0.0F, 0.0F, w, h, w, h);
        int width = (int) (w * progress);
        if (width > 0) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, fill, left, style.textureY(), 0.0F, 0.0F, width, h, w, h);
        }
    }

    /** Own frames: background and fill rows of the sheet like a vanilla bar, the frame (200x32) on top. */
    private static void sheet(GuiGraphicsExtractor graphics, BossStyle style, float progress) {
        Identifier texture = SHEETS.get(style);
        int left = -BAR_WIDTH / 2;
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, left, 0, 0.0F, 0.0F, BAR_WIDTH, BAR_HEIGHT, 256, 64);
        int width = (int) (progress * BAR_WIDTH);
        if (width > 0) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, left, 0, 0.0F, 5.0F, width, BAR_HEIGHT, 256, 64);
        }
        int frameWidth = style.textureWidth();
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, -frameWidth / 2, style.textureY(), 0.0F, 16.0F, frameWidth,
                style.height(), 256, 64);
    }

    /**
     * Head of the boss in the middle of the bar: the live boss entity, cut to a square around its eyes, facing the
     * viewer. {@code centerX/centerY} and {@code scale} are absolute GUI values (picture-in-picture ignores the pose).
     */
    static void drawHead(GuiGraphicsExtractor graphics, LivingEntity boss, BossStyle style, float centerX, float centerY,
                         float scale) {
        Minecraft minecraft = Minecraft.getInstance();
        EntityRenderState state = minecraft.getEntityRenderDispatcher().extractEntity(boss, 1.0F);
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180.0F;
            living.yRot = 0.0F;
            living.xRot = 0.0F;
            living.hasRedOverlay = false;
        }
        state.nameTag = null;
        state.scoreText = null;
        state.shadowPieces.clear();
        state.lightCoords = 0xF000F0;
        state.outlineColor = EntityRenderState.NO_OUTLINE;
        float half = style.headSize() * scale / 2.0F;
        int x0 = Math.round(centerX - half);
        int y0 = Math.round(centerY - half);
        int x1 = Math.round(centerX + half);
        int y1 = Math.round(centerY + half);
        // About one head (half a block on a humanoid) fills the box; large bosses are capped so the face stays visible.
        float headBlocks = Math.clamp(boss.getBbWidth() * 0.75F, 0.5F, 2.0F);
        float pixelsPerBlock = (x1 - x0) / headBlocks;
        Vector3f translation = new Vector3f(0.0F, boss.getEyeHeight(), 0.0F);
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
        graphics.entity(state, pixelsPerBlock, translation, rotation, null, x0, y0, x1, y1);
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

    private static final Identifier BAREBONES = texture("barebones");
    private static final Identifier IMMORTAL = texture("immortal");
    private static final Identifier IMMORTAL_FILL = texture("immortal_fill");
    private static final Identifier NAMELESS_GUARDIAN = texture("nameless_guardian");
    private static final Identifier NAMELESS_GUARDIAN_FILL = texture("nameless_guardian_fill");

    private static final Map<BossStyle, Identifier> SHEETS = sheets();

    private static Map<BossStyle, Identifier> sheets() {
        Map<BossStyle, Identifier> map = new EnumMap<>(BossStyle.class);
        for (BossStyle style : BossStyle.values()) {
            if (style.kind() == BossStyle.Kind.SHEET) {
                map.put(style, texture(style.name().toLowerCase(Locale.ROOT)));
            }
        }
        return map;
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(HealthBarConfig.MOD_ID, "textures/gui/boss/" + name + ".png");
    }

    private static Identifier sprite(String name) {
        return Identifier.fromNamespaceAndPath("minecraft", "boss_bar/" + name);
    }
}
