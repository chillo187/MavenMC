package net.mavenmc.hud.client;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.mavenmc.hud.api.HudModule;
import net.mavenmc.hud.config.HudConfig;
import net.mavenmc.hud.layout.LayoutMath;
import net.mavenmc.hud.layout.ModuleLayout;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.joml.Matrix3x2fStack;

/**
 * Draws all visible modules as one Fabric HUD element (added after the vanilla HUD). Hidden together with the
 * vanilla HUD (F1) and in spectator mode.
 */
public final class HudRenderer implements HudElement {
    /** Space between the background edge and the module content (unscaled GUI pixels). */
    public static final int PADDING = 2;

    private int modulesDrawnLastFrame;
    /** Benchmark (client game test only): nanoseconds spent per frame, recorded while not null. */
    private long[] frameNanos;
    private int recordedFrames;

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        if (frameNanos == null) {
            extract(graphics);
            return;
        }
        long start = System.nanoTime();
        extract(graphics);
        if (recordedFrames < frameNanos.length) {
            frameNanos[recordedFrames++] = System.nanoTime() - start;
        }
    }

    private void extract(GuiGraphicsExtractor graphics) {
        modulesDrawnLastFrame = 0;
        Minecraft minecraft = Minecraft.getInstance();
        HudConfig config = TrueHudClient.config();
        if (!config.enabled() || minecraft.player == null || minecraft.player.isSpectator() || minecraft.gui.hud.isHidden()
                || minecraft.gui.screen() instanceof HudEditorScreen) {
            return;
        }
        int screenWidth = graphics.guiWidth();
        int screenHeight = graphics.guiHeight();
        List<HudModule> modules = HudModules.live();
        for (int i = 0; i < modules.size(); i++) {
            HudModule module = modules.get(i);
            ModuleLayout layout = HudModules.layout(config, module);
            if (!layout.visible() || !module.hasContent(minecraft)) {
                continue;
            }
            draw(graphics, minecraft, module, layout, config.hudScale(), screenWidth, screenHeight);
            modulesDrawnLastFrame++;
        }
    }

    /** Screen rectangle of a module including its background (also used by the HUD editor). */
    public static LayoutMath.Rect bounds(Minecraft minecraft, HudModule module, ModuleLayout layout, int hudScale,
                                         int screenWidth, int screenHeight) {
        float factor = LayoutMath.scaleFactor(hudScale, layout.scale());
        int width = LayoutMath.scaled(module.width(minecraft) + 2 * PADDING, factor);
        int height = LayoutMath.scaled(module.height(minecraft) + 2 * PADDING, factor);
        return LayoutMath.place(layout.anchor(), layout.offsetX(), layout.offsetY(), width, height, screenWidth, screenHeight);
    }

    static void draw(GuiGraphicsExtractor graphics, Minecraft minecraft, HudModule module, ModuleLayout layout, int hudScale,
                     int screenWidth, int screenHeight) {
        LayoutMath.Rect rect = bounds(minecraft, module, layout, hudScale, screenWidth, screenHeight);
        if (module instanceof net.mavenmc.hud.client.modules.InspectorModule && layout.anchor().row() == 0) {
            // Like Jade's "push down": stay below the boss bars (vanilla: first bar at y 12, then every 19 px).
            int bars = ((net.mavenmc.hud.client.mixin.BossHealthOverlayAccessor) minecraft.gui.hud.getBossOverlay()).trueHud$events().size();
            if (bars > 0) {
                int below = Math.min(12 + bars * 19, screenHeight / 3);
                if (rect.y() < below) {
                    rect = new LayoutMath.Rect(rect.x(), below, rect.width(), rect.height());
                }
            }
        }
        float factor = LayoutMath.scaleFactor(hudScale, layout.scale());
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(rect.x(), rect.y());
        pose.scale(factor, factor);
        if (layout.backgroundOpacity() > 0) {
            graphics.fill(0, 0, module.width(minecraft) + 2 * PADDING, module.height(minecraft) + 2 * PADDING,
                    layout.backgroundArgb());
        }
        pose.translate(PADDING, PADDING);
        module.render(graphics, minecraft, layout.textArgb());
        pose.popMatrix();
    }

    /** Starts recording the time per frame for up to {@code frames} frames (client game test benchmark). */
    public void startRecording(int frames) {
        recordedFrames = 0;
        frameNanos = new long[frames];
    }

    /** Stops recording and returns the recorded times per frame in nanoseconds. */
    public long[] stopRecording() {
        long[] result = java.util.Arrays.copyOf(frameNanos, recordedFrames);
        frameNanos = null;
        return result;
    }

    /** Number of modules drawn in the last frame (for the client game test). */
    public int modulesDrawnLastFrame() {
        return modulesDrawnLastFrame;
    }
}
