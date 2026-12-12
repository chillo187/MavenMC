package net.mavenmc.essentials.client.beam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.BeamSettings;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * The soft loot beam (port of Loot Beams by Vitral): three crossed planes with a soft texture and two narrow brighter
 * planes as core, scrolling slowly upwards and fading out to the top, plus a glowing circle on the ground. Full bright,
 * drawn with Minecraft's beacon beam render types, so shader packs treat it as a beacon beam and give it their own beam
 * effect. While a shader pack is in use ({@link ShaderSupport}) the core is drawn as the solid layer of a beacon beam and
 * the rest as its translucent layer, like a vanilla beacon; without shaders everything is translucent (Vitral's look).
 */
public final class SoftBeam {
    static final Identifier BEAM = TrueEssentials.id("textures/misc/loot_beam.png");
    static final Identifier HALO = TrueEssentials.id("textures/misc/loot_beam_halo.png");
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final float RADIUS = 0.22F;
    private static final int OUTER_ALPHA = 150;
    private static final int CORE_ALPHA = 210;

    private SoftBeam() {
    }

    /**
     * Draws the beam at the origin of {@code poseStack} (the item).
     *
     * @param colour ARGB colour
     * @param time   ticks, for the scrolling and the pulse
     * @param fade   1 = full beam, less when the player stands close to the item
     * @param length factor for the height (shorter beam of ordinary items)
     */
    public static void submit(PoseStack poseStack, SubmitNodeCollector collector, int colour, float time, float fade, float length) {
        BeamSettings settings = TrueEssentialsClient.CONFIG.get().beams();
        int rgb = colour & 0xFFFFFF;
        float height = settings.height() * length;
        float radius = RADIUS * settings.width() / 100.0F;
        float scroll = -time * 0.02F;
        float pulse = settings.glowPulse() ? 0.5F + 0.5F * (float) Math.sin(time * 0.08F) : 0.5F;
        int outerAlpha = Math.round(OUTER_ALPHA * fade);
        int coreAlpha = Math.round(CORE_ALPHA * fade);
        if (settings.showBeam()) {
            boolean shader = ShaderSupport.glowing();
            collector.submitCustomGeometry(poseStack, RenderTypes.beaconBeam(BEAM, true), (pose, consumer) -> {
                for (int i = 0; i < 3; i++) {
                    double angle = Math.PI * i / 3.0;
                    plane(pose, consumer, (float) Math.cos(angle) * radius, (float) Math.sin(angle) * radius, height, rgb, outerAlpha, scroll);
                }
                if (!shader) {
                    core(pose, consumer, radius, height, rgb, coreAlpha, scroll);
                }
            });
            if (shader) {
                // Shader packs: the core as the solid part of a beacon beam, the outer planes as its translucent glow –
                // the two layers every pack knows from beacons and gives its own beam effect.
                collector.submitCustomGeometry(poseStack, RenderTypes.beaconBeam(BEAM, false),
                        (pose, consumer) -> core(pose, consumer, radius, height, rgb, 255, scroll));
            }
        }
        float glow = settings.groundGlow() / 100.0F;
        if (glow <= 0) {
            return;
        }
        collector.submitCustomGeometry(poseStack, RenderTypes.beaconBeam(HALO, true), (pose, consumer) -> {
            float r = (0.42F + 0.05F * pulse) * glow;
            int alpha = (int) (95.0F + 60.0F * pulse);
            float y = 0.02F;
            vertex(pose, consumer, -r, y, -r, rgb, alpha, 0, 0);
            vertex(pose, consumer, -r, y, r, rgb, alpha, 0, 1);
            vertex(pose, consumer, r, y, r, rgb, alpha, 1, 1);
            vertex(pose, consumer, r, y, -r, rgb, alpha, 1, 0);
            vertex(pose, consumer, r, y, -r, rgb, alpha, 1, 0);
            vertex(pose, consumer, r, y, r, rgb, alpha, 1, 1);
            vertex(pose, consumer, -r, y, r, rgb, alpha, 0, 1);
            vertex(pose, consumer, -r, y, -r, rgb, alpha, 0, 0);
        });
    }

    /** The two narrow, brighter core planes. */
    private static void core(PoseStack.Pose pose, VertexConsumer consumer, float radius, float height, int rgb, int alpha, float scroll) {
        for (int i = 0; i < 2; i++) {
            double angle = Math.PI / 4.0 + Math.PI * i / 2.0;
            plane(pose, consumer, (float) Math.cos(angle) * radius * 0.35F, (float) Math.sin(angle) * radius * 0.35F, height * 0.75F, rgb,
                    alpha, scroll * 1.6F);
        }
    }

    /** One vertical plane through the middle, seen from both sides; transparent at the top. */
    private static void plane(PoseStack.Pose pose, VertexConsumer consumer, float dx, float dz, float height, int rgb, int alpha, float scroll) {
        float bottom = scroll + height * 0.35F;
        vertex(pose, consumer, -dx, 0, -dz, rgb, alpha, 0, bottom);
        vertex(pose, consumer, dx, 0, dz, rgb, alpha, 1, bottom);
        vertex(pose, consumer, dx, height, dz, rgb, 0, 1, scroll);
        vertex(pose, consumer, -dx, height, -dz, rgb, 0, 0, scroll);
        vertex(pose, consumer, -dx, height, -dz, rgb, 0, 0, scroll);
        vertex(pose, consumer, dx, height, dz, rgb, 0, 1, scroll);
        vertex(pose, consumer, dx, 0, dz, rgb, alpha, 1, bottom);
        vertex(pose, consumer, -dx, 0, -dz, rgb, alpha, 0, bottom);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer consumer, float x, float y, float z, int rgb, int alpha, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(alpha << 24 | rgb).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
