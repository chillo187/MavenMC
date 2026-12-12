package net.mavenmc.essentials.client.beam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.BeamSettings;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The soft loot beam (port of Loot Beams by Vitral): three crossed planes with a soft texture and two narrow brighter
 * planes as core, scrolling slowly upwards and fading out to the top, plus a glowing circle on the ground. Full bright,
 * drawn with the beacon beam render type (translucent). In the glowing mode for shader packs ({@link ShaderSupport}) the
 * same geometry is drawn with the emissive "eyes" render type: shader packs draw beacon beams their own way (dithered,
 * as a wide bell), but light emissive geometry up with bloom.
 */
public final class SoftBeam {
    static final Identifier BEAM = TrueEssentials.id("textures/misc/loot_beam.png");
    static final Identifier HALO = TrueEssentials.id("textures/misc/loot_beam_halo.png");
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final float RADIUS = 0.22F;
    private static final int OUTER_ALPHA = 150;
    private static final int CORE_ALPHA = 210;
    /** Half size of a glowing mote (blocks), about a dust particle. */
    private static final float MOTE_SIZE = 0.045F;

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
            collector.submitCustomGeometry(poseStack, beamType(BEAM), (pose, consumer) -> {
                for (int i = 0; i < 3; i++) {
                    double angle = Math.PI * i / 3.0;
                    plane(pose, consumer, (float) Math.cos(angle) * radius, (float) Math.sin(angle) * radius, height, rgb, outerAlpha, scroll);
                }
                for (int i = 0; i < 2; i++) {
                    double angle = Math.PI / 4.0 + Math.PI * i / 2.0;
                    plane(pose, consumer, (float) Math.cos(angle) * radius * 0.35F, (float) Math.sin(angle) * radius * 0.35F, height * 0.75F,
                            rgb, coreAlpha, scroll * 1.6F);
                }
            });
        }
        float glow = settings.groundGlow() / 100.0F;
        if (glow <= 0) {
            return;
        }
        collector.submitCustomGeometry(poseStack, beamType(HALO), (pose, consumer) -> {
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

    private static RenderType beamType(Identifier texture) {
        return ShaderSupport.glowing() ? RenderTypes.eyes(texture) : RenderTypes.beaconBeam(texture, true);
    }

    /** Glowing motes of the shader mode: small soft dots facing the camera, in the beam colour. */
    public static void submitMotes(PoseStack poseStack, SubmitNodeCollector collector, int colour, List<Motes.Mote> motes, float partialTick) {
        if (motes.isEmpty()) {
            return;
        }
        int rgb = colour & 0xFFFFFF;
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        Quaternionf facing = new Quaternionf().rotationYXZ((float) Math.PI - camera.yRot() * Mth.DEG_TO_RAD, -camera.xRot() * Mth.DEG_TO_RAD, 0.0F);
        Vector3f right = facing.transform(new Vector3f(MOTE_SIZE, 0, 0));
        Vector3f up = facing.transform(new Vector3f(0, MOTE_SIZE, 0));
        List<Motes.Mote> snapshot = List.copyOf(motes);
        collector.submitCustomGeometry(poseStack, RenderTypes.eyes(HALO), (pose, consumer) -> {
            for (Motes.Mote mote : snapshot) {
                float x = mote.x(partialTick);
                float y = mote.y(partialTick);
                float z = mote.z(partialTick);
                int alpha = Math.round(255 * mote.strength());
                vertex(pose, consumer, x - right.x - up.x, y - right.y - up.y, z - right.z - up.z, rgb, alpha, 0, 1);
                vertex(pose, consumer, x + right.x - up.x, y + right.y - up.y, z + right.z - up.z, rgb, alpha, 1, 1);
                vertex(pose, consumer, x + right.x + up.x, y + right.y + up.y, z + right.z + up.z, rgb, alpha, 1, 0);
                vertex(pose, consumer, x - right.x + up.x, y - right.y + up.y, z - right.z + up.z, rgb, alpha, 0, 0);
            }
        });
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
