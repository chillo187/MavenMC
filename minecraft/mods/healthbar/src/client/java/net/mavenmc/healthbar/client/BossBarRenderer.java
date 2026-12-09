package net.mavenmc.healthbar.client;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.mavenmc.healthbar.bar.BossColor;
import net.mavenmc.healthbar.bar.BossStyle;
import net.mavenmc.healthbar.bar.HealthText;
import net.mavenmc.healthbar.bar.NameColor;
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
        FrameTimer.frame();
        long start = FrameTimer.begin();
        extractBars(graphics, vanilla, delta);
        FrameTimer.end(start);
    }

    private static void extractBars(GuiGraphicsExtractor graphics, HudElement vanilla,
                                    net.minecraft.client.DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        Map<UUID, LerpingBossEvent> events = ((BossHealthOverlayAccessor) minecraft.gui.hud.getBossOverlay()).trueHealthbar$events();
        java.util.List<LivingEntity> minis = MiniBosses.active();
        if (events.isEmpty() && minis.isEmpty()) {
            return;
        }
        HealthBarConfig config = TrueHealthBarClient.config();
        graphics.nextStratum();
        float scale = config.bossScale() / 100.0F;
        int center = graphics.guiWidth() / 2;
        BossStyle style = config.bossStyle();
        boolean wantHead = config.bossHead() && style.takesHead();
        // Tall frames start lower so their name stays on screen (vanilla and EEEAB keep y = 12).
        float y = Math.max(TOP, 1 - style.nameY(wantHead) * scale) + config.bossOffsetY();
        for (LerpingBossEvent event : events.values()) {
            LivingEntity boss = wantHead ? findBoss(minecraft, event.getName().getString()) : null;
            String text = text(minecraft, event, config);
            drawBoss(graphics, minecraft.font, style, center, y, scale, event.getName(), config.bossColor(),
                    event.getColor().ordinal(), config.bossNameColor(), event.getOverlay(), event.getProgress(), text,
                    config.bossName(), boss);
            y += style.step(!text.isEmpty(), boss != null) * scale;
            if (y >= graphics.guiHeight() / 3.0F) {
                return;
            }
        }
        // Mini-boss bars (HB5): red like a raid bar unless a fixed colour is chosen.
        for (int i = 0; i < minis.size(); i++) {
            LivingEntity mini = minis.get(i);
            float max = Math.max(1.0F, mini.getMaxHealth());
            String text = switch (config.bossText()) {
                case NONE, COUNT -> "";
                case PERCENT -> Math.round(mini.getHealth() / max * 100.0F) + "%";
                case VALUE -> HealthText.format(mini.getHealth(), max, HealthText.Mode.VALUE);
            };
            LivingEntity head = wantHead ? mini : null;
            drawBoss(graphics, minecraft.font, style, center, y, scale, mini.getDisplayName(), config.bossColor(),
                    BossEvent.BossBarColor.RED.ordinal(), config.bossNameColor(), BossEvent.BossBarOverlay.PROGRESS,
                    mini.getHealth() / max, text, config.bossName(), head);
            y += style.step(!text.isEmpty(), head != null) * scale;
            if (y >= graphics.guiHeight() / 3.0F) {
                return;
            }
        }
    }

    /** Health text of a boss bar: percent from the bar, value from the boss entity when it can be found. */
    static String text(Minecraft minecraft, BossEvent event, HealthBarConfig config) {
        return switch (config.bossText()) {
            case NONE, COUNT -> "";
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

    /**
     * One boss bar in the chosen style at {@code (centerX, y)} (GUI coordinates, bar top), also used by the settings
     * preview. With a head entity the head sits in the middle socket: socket backing, head, then the socket rim on top,
     * so the head looks set into the frame.
     */
    static void drawBoss(GuiGraphicsExtractor graphics, Font font, BossStyle style, float centerX, float y, float scale,
                         Component name, BossColor colorSetting, int vanillaColor, NameColor nameColor,
                         BossEvent.BossBarOverlay overlay, float progress, String text, boolean showName,
                         LivingEntity head) {
        float clamped = Math.clamp(progress, 0.0F, 1.0F);
        BossColor color = colorSetting.resolve(vanillaColor);
        boolean withHead = head != null && style.takesHead();
        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, y);
        graphics.pose().scale(scale, scale);
        switch (style.kind()) {
            case VANILLA -> vanilla(graphics, color, overlay, clamped);
            case EEEAB -> framed(graphics, style, color, clamped);
            case SHEET -> sheet(graphics, style, color, clamped);
        }
        if (withHead && style.kind() != BossStyle.Kind.SHEET) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, SOCKET, BossStyle.SOCKET_X, BossStyle.SOCKET_Y, 0.0F, 0.0F,
                    BossStyle.SOCKET, BossStyle.SOCKET, 32, 16);
        }
        graphics.pose().popMatrix();
        if (withHead) {
            boolean sheet = style.kind() == BossStyle.Kind.SHEET;
            int wx = sheet ? BossStyle.SHEET_WINDOW_X : BossStyle.SOCKET_WINDOW_X;
            int wy = sheet ? BossStyle.SHEET_WINDOW_Y : BossStyle.SOCKET_WINDOW_Y;
            int size = sheet ? BossStyle.SHEET_WINDOW : BossStyle.SOCKET_WINDOW;
            drawHead(graphics, head, centerX + wx * scale, y + wy * scale, size * scale);
            // The rim must cover the head picture, which is drawn as its own layer.
            graphics.nextStratum();
            graphics.pose().pushMatrix();
            graphics.pose().translate(centerX, y);
            graphics.pose().scale(scale, scale);
            if (sheet) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, SHEETS.get(style), -20, style.textureY(), 0.0F, 48.0F, 40,
                        32, 256, 96);
            } else {
                graphics.blit(RenderPipelines.GUI_TEXTURED, SOCKET, BossStyle.SOCKET_X, BossStyle.SOCKET_Y, 16.0F, 0.0F,
                        BossStyle.SOCKET, BossStyle.SOCKET, 32, 16);
            }
            graphics.pose().popMatrix();
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(centerX, y);
        graphics.pose().scale(scale, scale);
        if (showName) {
            int rgb = nameColor.rgb(style.nameColor());
            if (rgb < 0) {
                graphics.text(font, name, -font.width(name) / 2, style.nameY(withHead), 0xFFFFFFFF, true);
            } else {
                // Plain string, so the chosen colour wins over a colour inside the name component; centred by the
                // width of exactly what is drawn (a styled component can be wider than its plain text).
                String plain = name.getString();
                graphics.text(font, plain, -font.width(plain) / 2, style.nameY(withHead), 0xFF000000 | rgb, true);
            }
        }
        if (!text.isEmpty()) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(0.0F, style.textY(withHead));
            graphics.pose().scale(0.75F, 0.75F);
            graphics.text(font, text, -font.width(text) / 2, 0, 0xFFFFFFFF, true);
            graphics.pose().popMatrix();
        }
        graphics.pose().popMatrix();
    }

    private static void vanilla(GuiGraphicsExtractor graphics, BossColor color, BossEvent.BossBarOverlay overlay,
                                float progress) {
        int left = -BAR_WIDTH / 2;
        String colorName = color.name().toLowerCase(Locale.ROOT);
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

    /**
     * EEEAB frames: frame at x - 94, fill cut to {@code (int) (189 * progress)} like the original mod; the fill is
     * stored grey and tinted with the bar colour.
     */
    private static void framed(GuiGraphicsExtractor graphics, BossStyle style, BossColor color, float progress) {
        int w = style.textureWidth();
        int h = style.height();
        int left = -w / 2;
        Identifier frame = style == BossStyle.IMMORTAL ? IMMORTAL : NAMELESS_GUARDIAN;
        Identifier fill = style == BossStyle.IMMORTAL ? IMMORTAL_FILL : NAMELESS_GUARDIAN_FILL;
        graphics.blit(RenderPipelines.GUI_TEXTURED, frame, left, style.textureY(), 0.0F, 0.0F, w, h, w, h);
        int width = (int) (w * progress);
        if (width > 0) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, fill, left, style.textureY(), 0.0F, 0.0F, width, h, width, h, w, h,
                    0xFF000000 | color.rgb());
        }
    }

    /** Own frames: background, tinted grey fill, then the frame (200x32) on top. */
    private static void sheet(GuiGraphicsExtractor graphics, BossStyle style, BossColor color, float progress) {
        Identifier texture = SHEETS.get(style);
        int left = -BAR_WIDTH / 2;
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, left, 0, 0.0F, 0.0F, BAR_WIDTH, BAR_HEIGHT, 256, 96);
        int width = (int) (progress * BAR_WIDTH);
        if (width > 0) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, left, 0, 0.0F, 5.0F, width, BAR_HEIGHT, width, BAR_HEIGHT,
                    256, 96, 0xFF000000 | color.rgb());
        }
        int frameWidth = style.textureWidth();
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, -frameWidth / 2, style.textureY(), 0.0F, 16.0F, frameWidth,
                style.height(), 256, 96);
    }

    /**
     * Boss head in a square window (absolute GUI values; picture-in-picture ignores the pose): the live boss entity
     * facing the viewer, its face filling the window.
     */
    static void drawHead(GuiGraphicsExtractor graphics, LivingEntity boss, float x, float y, float size) {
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
        int x0 = Math.round(x);
        int y0 = Math.round(y);
        int x1 = Math.round(x + size);
        int y1 = Math.round(y + size);
        // About one head (half a block on a humanoid) fills the window; large bosses are capped.
        float headBlocks = Math.clamp(boss.getBbWidth() * 0.6F, 0.5F, 2.0F);
        float pixelsPerBlock = (x1 - x0) / headBlocks;
        // Centre a little below the eyes, where the middle of the face is.
        Vector3f translation = new Vector3f(0.0F, boss.getEyeHeight() - headBlocks * 0.12F, 0.0F);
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

    private static final Identifier IMMORTAL = texture("immortal");
    private static final Identifier IMMORTAL_FILL = texture("immortal_fill");
    private static final Identifier NAMELESS_GUARDIAN = texture("nameless_guardian");
    private static final Identifier NAMELESS_GUARDIAN_FILL = texture("nameless_guardian_fill");

    private static final Identifier SOCKET = texture("socket");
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
