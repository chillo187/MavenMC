package net.mavenmc.portals.client.view;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.mavenmc.portals.TruePortals;
import net.mavenmc.portals.link.PortalBox;
import net.mavenmc.portals.view.ViewLinksPayload;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Portal view feasibility test (owner 2026-12-12): one portal shows live what is behind its partner portal.
 *
 * <p>How: before the normal level picture, the level is drawn a second time into an own render target, from a camera
 * that stands where the player would stand relative to the partner portal. Then the portal's surface is drawn with that
 * picture, each point taking the pixel at the same place on screen – so it looks like a window to the other end. Only
 * the nearest visible linked portal is drawn, only in the same dimension, no portals inside portals.
 */
public final class PortalView {
    private static final Logger LOGGER = LoggerFactory.getLogger("true_portals/portal_view");
    private static final Identifier TEXTURE_ID = TruePortals.id("portal_view");
    private static final double RANGE = 48;
    private static final int SUBDIVISIONS = 4;

    private static List<ViewLinksPayload.Link> links = List.of();
    private static boolean enabled = true;
    /** True while the second picture is drawn (the main render target is swapped meanwhile). */
    private static boolean rendering;
    private static PortalCamera camera;
    private static TextureTarget target;
    private static PortalViewTexture texture;
    /** The portal whose surface shows the picture in this frame, or null. */
    private static ViewLinksPayload.Link shown;
    private static final List<SectionRenderDispatcher.RenderSection> visibleBackup = new ArrayList<>();
    private static final List<SectionRenderDispatcher.RenderSection> nearbyBackup = new ArrayList<>();
    private static int debugLogs;
    private static int debugPasses;
    private static long lastNanos;
    private static long totalNanos;
    private static int frames;

    private PortalView() {
    }

    public static void accept(ViewLinksPayload payload) {
        links = List.copyOf(payload.links());
    }

    public static void clear() {
        links = List.of();
        shown = null;
    }

    public static boolean toggle() {
        enabled = !enabled;
        return enabled;
    }

    public static boolean enabled() {
        return enabled;
    }

    public static boolean rendering() {
        return rendering;
    }

    /** The render target the level is drawn into while the second picture is made. */
    public static RenderTarget swappedTarget() {
        return rendering && !debugMainTarget ? target : null;
    }

    private static GlobalSettingsUniform globals;
    private static com.mojang.renderpearl.api.buffers.GpuBuffer mainGlobals;
    private static int gWidth;
    private static int gHeight;
    private static double gGlint;
    private static long gTime;
    private static float gPartial;
    private static int gBlur;
    private static boolean gRgss;

    /** The main frame's global shader settings (from the game's own update; ours are skipped). */
    public static void rememberGlobals(GlobalSettingsUniform uniform, int width, int height, double glint, long gameTime, float partial,
                                       int blur, boolean rgss) {
        if (uniform == globals) {
            return;
        }
        gWidth = width;
        gHeight = height;
        gGlint = glint;
        gTime = gameTime;
        gPartial = partial;
        gBlur = blur;
        gRgss = rgss;
    }

    /** Debug for the feasibility test: the whole second picture as a small image (only while it is drawn). */
    public static void debugHud(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
        if (debugThumbnail && texture != null && lastNanos > 0) {
            int w = 192;
            int h = 108;
            int x = graphics.guiWidth() - w - 4;
            graphics.fill(x - 1, 3, x + w + 1, h + 5, 0xFFFFFFFF);
            graphics.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, TEXTURE_ID, x, 4, 0, 0, w, h, w, h);
        }
    }

    public static boolean debugThumbnail;
    public static boolean debugZeroOffset;
    public static boolean debugNoIndirect;
    public static boolean debugPlainUv;
    /** Debug: draw the other end straight into the main picture and skip the normal level picture. */
    public static boolean debugMainTarget;
    public static boolean debugKeepLists;
    public static boolean debugMainCameraState;
    private static int debugUvLogs;
    private static double plainU;
    private static double plainV;

    /** Time of the last second picture in milliseconds (0 without one). */
    public static double lastMillis() {
        return lastNanos / 1_000_000.0;
    }

    /** Average time per second picture since the start, in milliseconds. */
    public static double averageMillis() {
        return frames == 0 ? 0 : totalNanos / 1_000_000.0 / frames;
    }

    /** Called at the start of {@code GameRenderer.renderLevel}: draws the second picture if a linked portal is in view. */
    public static boolean beforeLevel(GameRenderer gameRenderer) {
        beforeLevelInner(gameRenderer);
        return debugMainTarget && !rendering && shown != null;
    }

    private static void beforeLevelInner(GameRenderer gameRenderer) {
        shown = null;
        lastNanos = 0;
        Minecraft minecraft = Minecraft.getInstance();
        if (rendering || !enabled || links.isEmpty() || minecraft.level == null || minecraft.player == null) {
            return;
        }
        LevelRenderState state = gameRenderer.gameRenderState().levelRenderState;
        CameraRenderState main = state.cameraRenderState;
        if (main == null || main.cullFrustum == null) {
            return;
        }
        Vec3 eye = gameRenderer.mainCamera().position();
        ViewLinksPayload.Link best = null;
        double bestDistance = RANGE * RANGE;
        for (ViewLinksPayload.Link link : links) {
            AABB box = aabb(link.from());
            double distance = box.getCenter().distanceToSqr(eye);
            if (distance < bestDistance && main.cullFrustum.isVisible(box)) {
                best = link;
                bestDistance = distance;
            }
        }
        if (best == null) {
            return;
        }
        long start = System.nanoTime();
        RenderTarget mainTarget = gameRenderer.mainRenderTarget();
        if (target == null || target.width != mainTarget.width || target.height != mainTarget.height) {
            if (target != null) {
                target.destroyBuffers();
            }
            // Same formats as the main target: the level's pipelines are made for them.
            net.mavenmc.portals.client.mixin.RenderTargetAccessor formats = (net.mavenmc.portals.client.mixin.RenderTargetAccessor) mainTarget;
            target = new TextureTarget("true_portals portal view", mainTarget.width, mainTarget.height, formats.truePortals$colorFormat(),
                    formats.truePortals$depthFormat());
            LOGGER.info("portal view target {}x{} formats {} {}", mainTarget.width, mainTarget.height, formats.truePortals$colorFormat(),
                    formats.truePortals$depthFormat());
            if (texture == null) {
                texture = new PortalViewTexture();
                minecraft.getTextureManager().register(TEXTURE_ID, texture);
            }
            texture.bind(target, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
        }
        if (camera == null) {
            camera = new PortalCamera();
        }
        DeltaTracker delta = minecraft.getDeltaTracker();
        rendering = true;
        try {
            camera.setLevel(minecraft.level);
            camera.target(debugZeroOffset ? eye : eye.add(aabb(best.to()).getCenter().subtract(aabb(best.from()).getCenter())));
            // The level renderer does not clear its target itself (the game clears the main one each frame).
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(target.getColorTexture(), new Vector4f(0, 0, 0, 1),
                    target.getDepthTexture(), RenderSystem.DEFAULT_DEPTH_CLEAR_VALUE);
            camera.update(delta);
            // The main camera state with the portal camera's position and frustum: a freshly extracted state lacks values
            // that the game fills in elsewhere (the level then draws only the sky).
            CameraRenderState own = new CameraRenderState();
            camera.extractRenderState(own, delta);
            CameraRenderState view = copy(main);
            view.pos = own.pos;
            view.blockPos = own.blockPos;
            view.cullFrustum = own.cullFrustum;
            // Nothing in front of the other portal may be drawn (its frame, its surface, things before it): the near
            // plane of the projection is tilted onto the other portal's plane ("oblique near plane").
            view.projectionMatrix = oblique(new Matrix4f(main.projectionMatrix), main.viewRotationMatrix, camera.position(), best.to());
            // The level is not extracted a second time: that would move the section grid to the other end and back every
            // frame. Only the list of sections to draw is taken for the portal camera's frustum from the same graph.
            LevelRenderer levelRenderer = minecraft.levelRenderer;
            visibleBackup.clear();
            visibleBackup.addAll(levelRenderer.visibleSections());
            nearbyBackup.clear();
            nearbyBackup.addAll(levelRenderer.nearbyVisibleSections());
            if (!debugKeepLists) {
                levelRenderer.visibleSections().clear();
                levelRenderer.nearbyVisibleSections().clear();
            }
            if (!debugKeepLists) levelRenderer.sectionOcclusionGraph().addSectionsInFrustum(camera.getCullFrustum(), levelRenderer.visibleSections(),
                    levelRenderer.nearbyVisibleSections());
            if (debugPasses < 3) {
                LOGGER.info("sections: main {} / {}, portal {} / {}, camera {} frustum cam {} {} {}", visibleBackup.size(), nearbyBackup.size(),
                        levelRenderer.visibleSections().size(), levelRenderer.nearbyVisibleSections().size(), camera.position(),
                        camera.getCullFrustum().getCamX(), camera.getCullFrustum().getCamY(), camera.getCullFrustum().getCamZ());
            }
            if (levelRenderer.visibleSections().isEmpty()) {
                // Fallback for the test: the player's sections.
                levelRenderer.visibleSections().addAll(visibleBackup);
                levelRenderer.nearbyVisibleSections().addAll(nearbyBackup);
            }
            state.cameraRenderState = debugMainCameraState ? main : view;
            // Terrain is placed relative to the camera position in the global shader settings: give the second picture
            // its own copy with the portal camera's position, then switch back.
            mainGlobals = RenderSystem.getGlobalSettingsUniform();
            if (globals == null) {
                globals = new GlobalSettingsUniform();
            }
            globals.update(gWidth, gHeight, gGlint, gTime, gPartial, gBlur, camera.position(), gRgss);
            boolean indirect = state.shouldUseMultiDrawIndirectForTerrain;
            if (debugNoIndirect) {
                state.shouldUseMultiDrawIndirectForTerrain = false;
            }
            if (debugPasses < 3) {
                LOGGER.info("indirect terrain: {}", indirect);
            }
            try {
                gameRenderer.renderLevel();
            } finally {
                state.shouldUseMultiDrawIndirectForTerrain = indirect;
            }
        } catch (RuntimeException e) {
            LOGGER.error("Portal view failed, switched off", e);
            enabled = false;
        } finally {
            rendering = false;
            if (mainGlobals != null) {
                RenderSystem.setGlobalSettingsUniform(mainGlobals);
                mainGlobals = null;
            }
            state.cameraRenderState = main;
            LevelRenderer levelRenderer = minecraft.levelRenderer;
            levelRenderer.visibleSections().clear();
            levelRenderer.visibleSections().addAll(visibleBackup);
            levelRenderer.nearbyVisibleSections().clear();
            levelRenderer.nearbyVisibleSections().addAll(nearbyBackup);
        }
        shown = best;
        if (debugPasses < 3) {
            debugPasses++;
            LOGGER.info("portal pass done: link {} -> {}", best.from(), best.to());
        }
        lastNanos = System.nanoTime() - start;
        totalNanos += lastNanos;
        frames++;
    }

    /** Draws the surface of the shown portal with the second picture (level submit phase of the main picture). */
    public static void collect(LevelRenderContext context) {
        ViewLinksPayload.Link link = shown;
        Minecraft minecraft = Minecraft.getInstance();
        if (link != null && debugLogs < 4) {
            debugLogs++;
            LOGGER.info("collect: rendering={} texture={} thread={}", rendering, texture != null, Thread.currentThread().getName());
        }
        if (link == null || rendering || texture == null) {
            return;
        }
        CameraRenderState cam = minecraft.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
        Camera main = minecraft.gameRenderer.mainCamera();
        Vec3 c = main.position();
        Matrix4f viewProj = new Matrix4f(cam.projectionMatrix).mul(cam.viewRotationMatrix);
        PortalBox b = link.from();
        boolean alongX = b.minZ() == b.maxZ();
        boolean lying = b.minY() == b.maxY() && !(b.minX() == b.maxX()) && !alongX;
        // Opaque, unlit: the level picture's alpha is not meaningful, and the window must not be shaded like a block face.
        RenderType type = RenderTypes.beaconBeam(TEXTURE_ID, false);
        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();
        poseStack.translate(-c.x, -c.y, -c.z);
        context.submitNodeCollector().submitCustomGeometry(poseStack, type, (pose, consumer) -> {
            if (lying) {
                double y = b.minY() + 0.5;
                quads(consumer, pose, viewProj, c, b.minX(), y, b.minZ(), b.maxX() + 1 - b.minX(), 0, 0, 0, 0, b.maxZ() + 1 - b.minZ());
            } else if (alongX) {
                for (double z : new double[] {b.minZ() + 0.36, b.minZ() + 0.64}) {
                    quads(consumer, pose, viewProj, c, b.minX(), b.minY(), z, b.maxX() + 1 - b.minX(), 0, 0, 0, b.maxY() + 1 - b.minY(), 0);
                }
            } else {
                for (double x : new double[] {b.minX() + 0.36, b.minX() + 0.64}) {
                    quads(consumer, pose, viewProj, c, x, b.minY(), b.minZ(), 0, 0, b.maxZ() + 1 - b.minZ(), 0, b.maxY() + 1 - b.minY(), 0);
                }
            }
        });
        poseStack.popPose();
    }

    /** A grid of small quads over the area origin + s·u + t·v; texture coordinates = the vertex's place on screen. */
    private static void quads(VertexConsumer consumer, PoseStack.Pose pose, Matrix4f viewProj, Vec3 cam, double ox, double oy, double oz,
                              double ux, double uy, double uz, double vx, double vy, double vz) {
        int nu = (int) Math.max(1, Math.round(Math.abs(ux + uy + uz))) * SUBDIVISIONS;
        int nv = (int) Math.max(1, Math.round(Math.abs(vx + vy + vz))) * SUBDIVISIONS;
        for (int i = 0; i < nu; i++) {
            for (int j = 0; j < nv; j++) {
                double s0 = (double) i / nu;
                double s1 = (double) (i + 1) / nu;
                double t0 = (double) j / nv;
                double t1 = (double) (j + 1) / nv;
                plain(s0, t0);
                vertex(consumer, pose, viewProj, cam, ox + ux * s0 + vx * t0, oy + uy * s0 + vy * t0, oz + uz * s0 + vz * t0);
                plain(s1, t0);
                vertex(consumer, pose, viewProj, cam, ox + ux * s1 + vx * t0, oy + uy * s1 + vy * t0, oz + uz * s1 + vz * t0);
                plain(s1, t1);
                vertex(consumer, pose, viewProj, cam, ox + ux * s1 + vx * t1, oy + uy * s1 + vy * t1, oz + uz * s1 + vz * t1);
                plain(s0, t1);
                vertex(consumer, pose, viewProj, cam, ox + ux * s0 + vx * t1, oy + uy * s0 + vy * t1, oz + uz * s0 + vz * t1);
                // The same quad seen from the other side (the render type may cull back faces).
                vertex(consumer, pose, viewProj, cam, ox + ux * s0 + vx * t1, oy + uy * s0 + vy * t1, oz + uz * s0 + vz * t1);
                vertex(consumer, pose, viewProj, cam, ox + ux * s1 + vx * t1, oy + uy * s1 + vy * t1, oz + uz * s1 + vz * t1);
                vertex(consumer, pose, viewProj, cam, ox + ux * s1 + vx * t0, oy + uy * s1 + vy * t0, oz + uz * s1 + vz * t0);
                vertex(consumer, pose, viewProj, cam, ox + ux * s0 + vx * t0, oy + uy * s0 + vy * t0, oz + uz * s0 + vz * t0);
            }
        }
    }

    private static void plain(double s, double t) {
        plainU = s;
        plainV = 1 - t;
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Matrix4f viewProj, Vec3 cam, double x, double y, double z) {
        Vector4f clip = viewProj.transform(new Vector4f((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z), 1.0F));
        float w = Math.abs(clip.w) < 1.0E-4F ? 1.0E-4F : clip.w;
        float u = clip.x / w * 0.5F + 0.5F;
        // Render targets start at the bottom row.
        float v = 0.5F + clip.y / w * 0.5F;
        if (debugUvLogs < 4) {
            debugUvLogs++;
            LOGGER.info("uv debug: world {} {} {} clip {} -> u {} v {}", x, y, z, clip, u, v);
        }
        if (debugPlainUv) {
            // Debug: the whole picture squeezed onto the portal, to see what it contains.
            u = (float) plainU;
            v = (float) plainV;
        }
        consumer.addVertex(pose, (float) x, (float) y, (float) z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 1, 0);
    }

    private static int depthConvention = Integer.MIN_VALUE;

    /**
     * Oblique near plane (E. Lengyel): the projection keeps only what lies behind the plane of the portal {@code to},
     * seen from {@code camera}. Works for both depth conventions (-1..1 and 0..1); a reversed depth range is left alone.
     */
    private static Matrix4f oblique(Matrix4f projection, Matrix4f viewRotation, Vec3 camera, PortalBox to) {
        if (depthConvention == Integer.MIN_VALUE) {
            Vector4f near = projection.transform(new Vector4f(0, 0, -0.06F, 1));
            Vector4f far = projection.transform(new Vector4f(0, 0, -500F, 1));
            float nz = near.z / near.w;
            float fz = far.z / far.w;
            depthConvention = nz < -0.5F ? -1 : (nz < fz ? 0 : 1);
            LOGGER.info("portal view depth range: near {} far {} -> convention {}", nz, fz, depthConvention);
        }
        AABB box = aabb(to);
        Vec3 center = box.getCenter();
        // The portal plane and its normal, pointing away from the camera.
        Vec3 normal;
        if (to.minY() == to.maxY() && to.minX() != to.maxX() && to.minZ() != to.maxZ()) {
            normal = new Vec3(0, camera.y < center.y ? 1 : -1, 0);
        } else if (to.minZ() == to.maxZ()) {
            normal = new Vec3(0, 0, camera.z < center.z ? 1 : -1);
        } else {
            normal = new Vec3(camera.x < center.x ? 1 : -1, 0, 0);
        }
        // Just behind the other portal's blocks: its surface and frame front are cut away, only what lies behind stays.
        Vec3 point = center.add(normal.scale(0.55));
        Vector4f n = viewRotation.transform(new Vector4f((float) normal.x, (float) normal.y, (float) normal.z, 0));
        Vector4f p = viewRotation.transform(new Vector4f((float) (point.x - camera.x), (float) (point.y - camera.y), (float) (point.z - camera.z), 1));
        Vector4f plane = new Vector4f(n.x, n.y, n.z, -(n.x * p.x + n.y * p.y + n.z * p.z));
        if (plane.w > 0) {
            // The camera is already behind the plane: no clipping.
            return projection;
        }
        Matrix4f inverse = new Matrix4f(projection).invert();
        Matrix4f m = new Matrix4f(projection);
        if (depthConvention == 1) {
            // Reversed depth (near = 1, far = 0, far plane at infinity): near plane = row 4 - row 3, so row 3 becomes
            // row 4 - a·plane; a puts the far plane through the farthest frustum corner (at a small depth value).
            Vector4f row4 = new Vector4f(m.m03(), m.m13(), m.m23(), m.m33());
            // a may not cut off any far frustum corner that lies behind the portal plane: the smallest such value.
            float a = Float.MAX_VALUE;
            for (int corner = 0; corner < 4; corner++) {
                Vector4f q = inverse.transform(new Vector4f((corner & 1) == 0 ? -1 : 1, (corner & 2) == 0 ? -1 : 1, 1.0E-4F, 1));
                float side = plane.dot(q);
                if (side > 0) {
                    a = Math.min(a, row4.dot(q) / side);
                }
            }
            if (!(a > 0) || !Float.isFinite(a) || a == Float.MAX_VALUE) {
                return projection;
            }
            m.m02(row4.x - a * plane.x);
            m.m12(row4.y - a * plane.y);
            m.m22(row4.z - a * plane.z);
            m.m32(row4.w - a * plane.w);
            return m;
        }
        Vector4f q = inverse.transform(new Vector4f(Math.signum(plane.x), Math.signum(plane.y), 1, 1));
        float dot = plane.dot(q);
        if (depthConvention == -1) {
            float scale = 2.0F / dot;
            m.m02(plane.x * scale - m.m03());
            m.m12(plane.y * scale - m.m13());
            m.m22(plane.z * scale - m.m23());
            m.m32(plane.w * scale - m.m33());
        } else {
            float scale = 1.0F / dot;
            m.m02(plane.x * scale);
            m.m12(plane.y * scale);
            m.m22(plane.z * scale);
            m.m32(plane.w * scale);
        }
        return m;
    }

    /** Field-by-field copy of a camera render state (the class has no copy method). */
    private static CameraRenderState copy(CameraRenderState from) {
        CameraRenderState to = new CameraRenderState();
        for (java.lang.reflect.Field field : CameraRenderState.class.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers()) || java.lang.reflect.Modifier.isFinal(field.getModifiers())) {
                continue;
            }
            try {
                field.setAccessible(true);
                field.set(to, field.get(from));
            } catch (ReflectiveOperationException e) {
                LOGGER.warn("Cannot copy camera field {}", field.getName());
            }
        }
        return to;
    }

    private static AABB aabb(PortalBox b) {
        return new AABB(b.minX(), b.minY(), b.minZ(), b.maxX() + 1, b.maxY() + 1, b.maxZ() + 1);
    }
}
