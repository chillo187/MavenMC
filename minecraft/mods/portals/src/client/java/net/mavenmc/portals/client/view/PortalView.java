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
import net.mavenmc.portals.link.ExitTurn;
import net.mavenmc.portals.link.PortalBox;
import net.mavenmc.portals.view.ViewPlace;
import net.mavenmc.portals.view.ViewPortals;
import net.mavenmc.portals.view.ViewWindow;
import net.mavenmc.portals.view.ViewLinksPayload;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.GlobalSettingsUniform;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.mavenmc.portals.client.mixin.GameRendererViewAccessor;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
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
    private static final RenderType VEIL_TYPE = RenderTypes.entityTranslucent(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS);
    private static final Matrix4f shownProjection = new Matrix4f();
    private static boolean shownProjectionKnown;
    private static Matrix4f cutView;
    private static Vec3 cutCamera;
    private static Vec3 cutNormalNow;
    private static Vec3 cutPointNow;
    /** For the game test: veil strength in percent instead of the setting's (-1 = the setting). */
    private static int testVeil = -1;
    private static final int ARRIVAL_FRAMES = 60;
    private static int arrivalFrames;
    /** For the game test: place the picture without bobbing, tilt and warp, as before 2026-12-13 (comparison). */
    private static boolean testPlainPlacement;
    /** Blocks the opening is taken larger by when picking the sections seen through it. */
    private static final double WINDOW_MARGIN = 0.1;
    /** How far in front of the portal block's middle the picture is drawn (the block's faces lie at 0.125). */
    private static final double QUAD_OFFSET = 0.14;
    /** Draw only the sections seen through the opening (off only for the game test's comparison). */
    private static boolean narrow = true;
    private static int lastSections;
    /** Sections around the other end that the view may draw (chunks in every direction). */
    private static final int MAX_SECTION_RADIUS = 12;

    private static List<ViewLinksPayload.Link> links = List.of();
    /** Off by default (owner's test 2026-12-12 showed a broken picture on a real graphics card); key O switches it on. */
    private static boolean enabled = false;
    /** True while the second picture is drawn (the main render target is swapped meanwhile). */
    private static boolean rendering;
    private static PortalCamera camera;
    private static TextureTarget target;
    private static PortalViewTexture texture;
    /** The portal whose surface shows the picture in this frame, or null. */
    private static ViewLinksPayload.Link shown;
    private static final List<SectionRenderDispatcher.RenderSection> visibleBackup = new ArrayList<>();
    private static final List<SectionRenderDispatcher.RenderSection> nearbyBackup = new ArrayList<>();
    private static int diagnostics;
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

    /**
     * Sodium (own terrain renderer) and Iris (own shader pipeline) replace the parts of the level renderer the portal view
     * builds on; the owner's test with both showed a broken picture. Until a compatibility layer exists the view stays
     * off with them.
     */
    public static boolean supported() {
        return !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("sodium")
                && !net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("iris");
    }

    public static void setEnabled(boolean on) {
        enabled = on && supported();
    }

    public static void setTestPlainPlacement(boolean plain) {
        testPlainPlacement = plain;
    }

    /** The player just walked through a portal seamlessly: help the main picture over the next pictures. */
    public static void arrived() {
        arrivalFrames = ARRIVAL_FRAMES;
    }

    public static List<ViewLinksPayload.Link> links() {
        return links;
    }

    public static void setTestVeil(int percent) {
        testVeil = percent;
    }

    public static boolean enabled() {
        return enabled;
    }

    public static boolean rendering() {
        return rendering;
    }

    /** The render target the level is drawn into while the second picture is made. */
    public static RenderTarget swappedTarget() {
        return rendering ? target : null;
    }

    private static GlobalSettingsUniform globals;
    /** Which render sections need a (re)build, from this frame's extraction. */
    private static net.minecraft.client.SectionUpdateTracker sectionTracker;
    /** Sections the view may hand to the builder per frame (nearest first), so a new view fills in without a stutter. */
    private static final int MAX_COMPILES_PER_FRAME = 16;
    private static ProjectionMatrixBuffer projectionBuffer;
    private static ProjectionMatrixBuffer mainProjection;
    private static com.mojang.renderpearl.api.buffers.GpuBuffer mainGlobals;
    private static int gWidth;
    private static int gHeight;
    private static double gGlint;
    private static long gTime;
    private static float gPartial;
    private static int gBlur;
    private static boolean gRgss;

    /** The main frame's global shader settings (from the game's own update; ours are skipped). */
    public static void rememberExtraction(net.minecraft.client.renderer.extract.LevelExtractor levelExtractor,
                                          net.minecraft.client.SectionUpdateTracker tracker, float partial) {
        extractor = levelExtractor;
        sectionTracker = tracker;
        extractPartial = partial;
    }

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


    /** For the game test: compare the cost with and without picking sections by the opening. */
    public static void setNarrow(boolean value) {
        narrow = value;
        totalNanos = 0;
        frames = 0;
    }

    /** World sections drawn for the last second picture. */
    public static int lastSections() {
        return lastSections;
    }

    /** Time of the last second picture in milliseconds (0 without one). */
    public static double lastMillis() {
        return lastNanos / 1_000_000.0;
    }

    /** Average time per second picture since the start, in milliseconds. */
    public static double averageMillis() {
        return frames == 0 ? 0 : totalNanos / 1_000_000.0 / frames;
    }

    /**
     * The level's finished projection matrix, on its way to the shaders. Main picture: remembered, so the portal's
     * picture is placed exactly where the portal is on screen. Second picture: the cut behind the other portal goes in.
     */
    public static Matrix4f levelProjection(Matrix4f projection) {
        if (rendering) {
            return cutView == null ? projection : oblique(projection, cutView, cutCamera, cutNormalNow, cutPointNow);
        }
        shownProjection.set(projection);
        shownProjectionKnown = true;
        return projection;
    }

    /** Called at the start of {@code GameRenderer.renderLevel}: draws the second picture if a linked portal is in view. */
    public static void beforeLevel(GameRenderer gameRenderer) {
        shown = null;
        lastNanos = 0;
        Minecraft minecraft = Minecraft.getInstance();
        if (rendering || !enabled || !supported() || links.isEmpty() || minecraft.level == null || minecraft.player == null) {
            return;
        }
        LevelRenderState state = gameRenderer.gameRenderState().levelRenderState;
        CameraRenderState main = state.cameraRenderState;
        if (main == null || main.cullFrustum == null) {
            return;
        }
        if (arrivalFrames > 0) {
            arrivalFrames--;
            fillMainSections(minecraft.levelRenderer, main, minecraft.options.getEffectiveRenderDistance());
        }
        Vec3 eye = gameRenderer.mainCamera().position();
        ViewLinksPayload.Link best = null;
        double bestDistance = RANGE * RANGE;
        int renderDistance = minecraft.options.getEffectiveRenderDistance();
        for (ViewLinksPayload.Link link : links) {
            AABB box = aabb(link.from());
            double distance = box.getCenter().distanceToSqr(eye);
            Vec3 other = aabb(link.to()).getCenter();
            if (distance < bestDistance && main.cullFrustum.isVisible(box)
                    && net.mavenmc.portals.view.ViewRange.reachable(eye.x, eye.z, other.x, other.z, renderDistance)) {
                best = link;
                bestDistance = distance;
            }
        }
        if (best == null) {
            return;
        }
        long start = System.nanoTime();
        RenderTarget mainTarget = gameRenderer.mainRenderTarget();
        net.mavenmc.portals.config.PortalsConfig config = TruePortals.config();
        // The picture can be drawn smaller than the screen (setting "Sharpness of the picture"); it is stretched over the
        // portal when shown.
        float scale = config.viewResolution().scale();
        int width = Math.max(16, Math.round(mainTarget.width * scale));
        int height = Math.max(16, Math.round(mainTarget.height * scale));
        if (target == null || target.width != width || target.height != height) {
            if (target != null) {
                target.destroyBuffers();
            }
            // Same formats as the main target: the level's pipelines are made for them.
            net.mavenmc.portals.client.mixin.RenderTargetAccessor formats = (net.mavenmc.portals.client.mixin.RenderTargetAccessor) mainTarget;
            target = new TextureTarget("true_portals portal view", width, height, formats.truePortals$colorFormat(),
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
            // The camera keeps the player's place relative to the portal; between upright portals that face different
            // ways it turns by a quarter like the player does when walking through. Without the turn it stood in the other
            // portal's plane and half the picture was cut away (owner's test 2026-12-13).
            Vec3 fromCenter = aabb(best.from()).getCenter();
            Vec3 toCenter = aabb(best.to()).getCenter();
            BlockState fromState = portalState(minecraft.level, best.from());
            BlockState toState = portalState(minecraft.level, best.to());
            boolean turned = fromState != null && toState != null && ExitTurn.turns(fromState, toState);
            Vec3 cutNormal = ViewPlace.cutNormal(eye, fromCenter, normal(fromState, best.from()), turned);
            // Pushed forward by the thickness of the passage, exactly like the player is when walking through (ViewPlace).
            camera.target(ViewPlace.camera(eye, fromCenter, ViewPlace.passage(toCenter, cutNormal), turned), turned ? 90.0F : 0.0F);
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
            if (turned) {
                // The main view turned by a quarter (new objects: the copy shares the main state's).
                view.viewRotationMatrix = new Matrix4f(main.viewRotationMatrix).rotateY((float) (Math.PI / 2));
                view.orientation = new org.joml.Quaternionf().rotationY((float) (-Math.PI / 2)).mul(main.orientation);
                view.yRot = main.yRot + 90.0F;
            }
            // Nothing in front of the other portal may be drawn (its frame, its surface, things before it): the near
            // plane of the projection is tilted onto the other portal's plane ("oblique near plane").
            // The cut is put into the projection where the game has finished it (see levelProjection): bobbing, tilt and
            // warp are added there, and the cut has to be made in the finished one.
            cutView = view.viewRotationMatrix;
            cutCamera = camera.position();
            cutNormalNow = cutNormal;
            cutPointNow = ViewPlace.cutPoint(toCenter, cutNormal);
            lastCamera = camera.position();
            ViewWindow window = narrow ? window(eye, best.from(), fromState, fromCenter, toCenter, turned, cutNormal) : null;
            lastTurned = turned;
            // The level is not extracted a second time: that would move the section grid to the other end and back every
            // frame. Only the list of sections to draw is taken for the portal camera's frustum from the same graph.
            LevelRenderer levelRenderer = minecraft.levelRenderer;
            visibleBackup.clear();
            visibleBackup.addAll(levelRenderer.visibleSections());
            nearbyBackup.clear();
            nearbyBackup.addAll(levelRenderer.nearbyVisibleSections());
            levelRenderer.visibleSections().clear();
            levelRenderer.nearbyVisibleSections().clear();
            // Own section list for the portal camera: the occlusion graph only holds what the player can see, so the far
            // side of the view was cut off (owner's test 2026-12-13). All sections of the grid around the other end that
            // lie in the portal camera's frustum, near ones first.
            collectSections(levelRenderer, camera, minecraft.options.getEffectiveRenderDistance(), window);
            fillPicture(state, config, delta, window);
            state.cameraRenderState = view;
            // Terrain is placed relative to the camera position in the global shader settings: give the second picture
            // its own copy with the portal camera's position, then switch back.
            mainGlobals = RenderSystem.getGlobalSettingsUniform();
            if (globals == null) {
                globals = new GlobalSettingsUniform();
            }
            globals.update(width, height, gGlint, gTime, gPartial, gBlur, camera.position(), gRgss);
            // Own projection buffer as well: the main picture writes the shared one again in the same frame, and the
            // graphics card may only draw later (owner's test 2026-12-12: the main world was cut by the portal's plane).
            GameRendererViewAccessor buffers = (GameRendererViewAccessor) gameRenderer;
            mainProjection = buffers.truePortals$levelProjectionMatrixBuffer();
            if (projectionBuffer == null) {
                projectionBuffer = new ProjectionMatrixBuffer("true_portals portal view");
            }
            buffers.truePortals$setLevelProjectionMatrixBuffer(projectionBuffer);
            gameRenderer.renderLevel();
        } catch (RuntimeException e) {
            LOGGER.error("Portal view failed, switched off", e);
            enabled = false;
        } finally {
            rendering = false;
            if (mainProjection != null) {
                ((GameRendererViewAccessor) gameRenderer).truePortals$setLevelProjectionMatrixBuffer(mainProjection);
                mainProjection = null;
            }
            if (mainGlobals != null) {
                RenderSystem.setGlobalSettingsUniform(mainGlobals);
                mainGlobals = null;
            }
            state.cameraRenderState = main;
            restorePicture(state, main);
            LevelRenderer levelRenderer = minecraft.levelRenderer;
            levelRenderer.visibleSections().clear();
            levelRenderer.visibleSections().addAll(visibleBackup);
            levelRenderer.nearbyVisibleSections().clear();
            levelRenderer.nearbyVisibleSections().addAll(nearbyBackup);
        }
        shown = enabled ? best : null;
        if (diagnostics < 3) {
            diagnostics++;
            LOGGER.info("portal view diagnostics: target {}x{} main {}x{} sections {} nearby {} indirect {} improvedTransparency {} camera {} offset link {} -> {}",
                    target.width, target.height, mainTarget.width, mainTarget.height, visibleBackup.size(), nearbyBackup.size(),
                    state.shouldUseMultiDrawIndirectForTerrain, gameRenderer.useImprovedTransparency(), camera.position(), best.from(), best.to());
        }
        lastNanos = System.nanoTime() - start;
        totalNanos += lastNanos;
        frames++;
    }

    /**
     * What is drawn in the picture besides the world's blocks (settings "Show ... in the picture"): the game only
     * collects the mobs, players and things the player himself can see, so they are collected anew for the camera at the
     * other end – otherwise a mob standing behind the other portal would only appear after walking through. Rain and
     * snow are set up around that camera as well. The main picture's own lists are put back afterwards.
     */
    private static void fillPicture(LevelRenderState state, net.mavenmc.portals.config.PortalsConfig config, DeltaTracker delta,
                                    ViewWindow window) {
        entityBackup.clear();
        entityBackup.addAll(state.entityRenderStates);
        entityCountBackup = state.lastEntityRenderStateCount;
        outlinesBackup = state.shouldShowEntityOutlines;
        pictureChanged = true;
        state.entityRenderStates.clear();
        state.shouldShowEntityOutlines = false;
        if (extractor != null && (config.viewPlayers() || config.viewMobs() || config.viewEntities())) {
            ((net.mavenmc.portals.client.mixin.LevelExtractorInvoker) extractor).truePortals$extractVisibleEntities(camera,
                    camera.getCullFrustum(), delta, state);
            state.entityRenderStates.removeIf(entity -> {
                boolean wanted = entity instanceof net.minecraft.client.renderer.entity.state.AvatarRenderState ? config.viewPlayers()
                        : entity instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState ? config.viewMobs()
                        : config.viewEntities();
                if (!wanted || window == null) {
                    return !wanted;
                }
                // Only what can be seen through the opening.
                double half = entity.boundingBoxWidth / 2.0 + 0.5;
                return !window.touches(entity.x - half, entity.y - 0.5, entity.z - half, entity.x + half,
                        entity.y + entity.boundingBoxHeight + 0.5, entity.z + half);
            });
        }
        particleBackup.clear();
        if (!config.viewEffects()) {
            particleBackup.addAll(state.particlesRenderState.particles);
            state.particlesRenderState.particles.clear();
        }
        Minecraft minecraft = Minecraft.getInstance();
        weatherChanged = !state.weatherRenderState.rainColumns.isEmpty() || !state.weatherRenderState.snowColumns.isEmpty()
                || state.weatherRenderState.intensity > 0;
        if (weatherChanged) {
            state.weatherRenderState.reset();
            if (config.viewEffects()) {
                minecraft.levelRenderer.weatherEffectRenderer().extractRenderState(minecraft.level, extractPartial, camera.position(),
                        state.weatherRenderState);
            }
        }
    }

    private static void restorePicture(LevelRenderState state, CameraRenderState main) {
        if (!pictureChanged) {
            return;
        }
        pictureChanged = false;
        state.entityRenderStates.clear();
        state.entityRenderStates.addAll(entityBackup);
        entityBackup.clear();
        state.lastEntityRenderStateCount = entityCountBackup;
        state.shouldShowEntityOutlines = outlinesBackup;
        if (!particleBackup.isEmpty()) {
            state.particlesRenderState.particles.addAll(particleBackup);
            particleBackup.clear();
        }
        if (weatherChanged) {
            Minecraft minecraft = Minecraft.getInstance();
            state.weatherRenderState.reset();
            if (minecraft.level != null) {
                minecraft.levelRenderer.weatherEffectRenderer().extractRenderState(minecraft.level, extractPartial, main.pos,
                        state.weatherRenderState);
            }
        }
    }

    private static final List<net.minecraft.client.renderer.entity.state.EntityRenderState> entityBackup = new ArrayList<>();
    private static final List<net.minecraft.client.renderer.state.level.ParticleGroupRenderState> particleBackup = new ArrayList<>();
    private static int entityCountBackup;
    private static boolean outlinesBackup;
    private static boolean pictureChanged;
    private static boolean weatherChanged;
    /** The game's level extractor and the partial tick of this picture's extraction (from the extractor mixin). */
    private static net.minecraft.client.renderer.extract.LevelExtractor extractor;
    private static float extractPartial;

    /** Draws the surface of the shown portal with the second picture (level submit phase of the main picture). */
    public static void collect(LevelRenderContext context) {
        ViewLinksPayload.Link link = shown;
        Minecraft minecraft = Minecraft.getInstance();
        if (link == null || rendering || texture == null) {
            return;
        }
        CameraRenderState cam = minecraft.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
        Camera main = minecraft.gameRenderer.mainCamera();
        Vec3 c = main.position();
        // The projection the main picture is really drawn with (bobbing, tilt and warp included): with the plain one the
        // picture swayed against the portal's frame while walking.
        Matrix4f viewProj = new Matrix4f(shownProjectionKnown && !testPlainPlacement ? shownProjection : cam.projectionMatrix)
                .mul(cam.viewRotationMatrix);
        PortalBox b = link.from();
        Vec3 faces = normal(portalState(minecraft.level, b), b);
        // The picture lies just in front of the portal block's face on the viewer's side: the block's own surface is so
        // dense that hardly anything shows through it (tried 2026-12-13).
        double side = faces.dot(c.subtract(aabb(b).getCenter())) >= 0 ? 1 : -1;
        double at = 0.5 + side * QUAD_OFFSET;
        double veilAt = 0.5 + side * (QUAD_OFFSET + 0.01);
        net.minecraft.world.level.Level level = minecraft.level;
        List<net.minecraft.core.BlockPos> cells = new ArrayList<>();
        // Only the portal's own cells (not the whole box: a heart or circle would get black corners).
        for (int x = b.minX(); x <= b.maxX(); x++) {
            for (int y = b.minY(); y <= b.maxY(); y++) {
                for (int z = b.minZ(); z <= b.maxZ(); z++) {
                    net.minecraft.core.BlockPos pos = new net.minecraft.core.BlockPos(x, y, z);
                    if (level != null && level.getBlockState(pos).getBlock() instanceof NetherPortalBlock) {
                        cells.add(pos);
                    }
                }
            }
        }
        if (cells.isEmpty()) {
            return;
        }
        // Opaque, unlit: the level picture's alpha is not meaningful, and the window must not be shaded like a block face.
        RenderType type = RenderTypes.beaconBeam(TEXTURE_ID, false);
        PoseStack poseStack = context.poseStack();
        poseStack.pushPose();
        poseStack.translate(-c.x, -c.y, -c.z);
        context.submitNodeCollector().submitCustomGeometry(poseStack, type, (pose, consumer) -> {
            for (net.minecraft.core.BlockPos cell : cells) {
                // Finer pieces close to the eye: the picture's place on screen is only exact at their corners.
                double distance = Math.sqrt(cell.distToCenterSqr(c.x, c.y, c.z));
                int pieces = distance < 2.5 ? 16 : distance < 6 ? 8 : SUBDIVISIONS;
                if (faces.y != 0) {
                    quads(consumer, pose, viewProj, c, pieces, cell.getX(), cell.getY() + at, cell.getZ(), 1, 0, 0, 0, 0, 1);
                } else if (faces.z != 0) {
                    quads(consumer, pose, viewProj, c, pieces, cell.getX(), cell.getY(), cell.getZ() + at, 1, 0, 0, 0, 1, 0);
                } else {
                    quads(consumer, pose, viewProj, c, pieces, cell.getX() + at, cell.getY(), cell.getZ(), 0, 0, 1, 0, 1, 0);
                }
            }
        });
        int veil = testVeil >= 0 ? testVeil : TruePortals.config().viewVeil();
        if (veil > 0) {
            // The portal's own swirling surface thinly over the picture (like Immersive Portals' nether portal overlay).
            int alpha = Math.round(veil * 255 / 100.0F);
            float nx = (float) (faces.x * side);
            float ny = (float) (faces.y * side);
            float nz = (float) (faces.z * side);
            context.submitNodeCollector().submitCustomGeometry(poseStack, VEIL_TYPE, (pose, consumer) -> {
                for (net.minecraft.core.BlockPos cell : cells) {
                    net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = minecraft.getModelManager().getBlockStateModelSet()
                            .getParticleMaterial(level.getBlockState(cell)).sprite();
                    float x = cell.getX();
                    float y = cell.getY();
                    float z = cell.getZ();
                    float w = (float) veilAt;
                    if (faces.y != 0) {
                        veil(consumer, pose, sprite, alpha, nx, ny, nz, x, y + w, z, x + 1, y + w, z, x + 1, y + w, z + 1, x, y + w, z + 1);
                    } else if (faces.z != 0) {
                        veil(consumer, pose, sprite, alpha, nx, ny, nz, x, y, z + w, x + 1, y, z + w, x + 1, y + 1, z + w, x, y + 1, z + w);
                    } else {
                        veil(consumer, pose, sprite, alpha, nx, ny, nz, x + w, y, z, x + w, y, z + 1, x + w, y + 1, z + 1, x + w, y + 1, z);
                    }
                }
            });
        }
        poseStack.popPose();
    }

    /** One see-through quad with the portal's texture: bottom left, bottom right, top right, top left. */
    private static void veil(VertexConsumer consumer, PoseStack.Pose pose, net.minecraft.client.renderer.texture.TextureAtlasSprite sprite,
                             int alpha, float nx, float ny, float nz, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        veilVertex(consumer, pose, ax, ay, az, sprite.getU0(), sprite.getV1(), alpha, nx, ny, nz);
        veilVertex(consumer, pose, bx, by, bz, sprite.getU1(), sprite.getV1(), alpha, nx, ny, nz);
        veilVertex(consumer, pose, cx, cy, cz, sprite.getU1(), sprite.getV0(), alpha, nx, ny, nz);
        veilVertex(consumer, pose, dx, dy, dz, sprite.getU0(), sprite.getV0(), alpha, nx, ny, nz);
    }

    private static void veilVertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, float u, float v, int alpha,
                                   float nx, float ny, float nz) {
        consumer.addVertex(pose, x, y, z).setColor(255, 255, 255, alpha).setUv(u, v)
                .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, nx, ny, nz);
    }

    /** A grid of small quads over the area origin + s·u + t·v; texture coordinates = the vertex's place on screen. */
    private static void quads(VertexConsumer consumer, PoseStack.Pose pose, Matrix4f viewProj, Vec3 cam, int pieces, double ox, double oy,
                              double oz, double ux, double uy, double uz, double vx, double vy, double vz) {
        int nu = (int) Math.max(1, Math.round(Math.abs(ux + uy + uz))) * pieces;
        int nv = (int) Math.max(1, Math.round(Math.abs(vx + vy + vz))) * pieces;
        for (int i = 0; i < nu; i++) {
            for (int j = 0; j < nv; j++) {
                double s0 = (double) i / nu;
                double s1 = (double) (i + 1) / nu;
                double t0 = (double) j / nv;
                double t1 = (double) (j + 1) / nv;
                vertex(consumer, pose, viewProj, cam, ox + ux * s0 + vx * t0, oy + uy * s0 + vy * t0, oz + uz * s0 + vz * t0);
                vertex(consumer, pose, viewProj, cam, ox + ux * s1 + vx * t0, oy + uy * s1 + vy * t0, oz + uz * s1 + vz * t0);
                vertex(consumer, pose, viewProj, cam, ox + ux * s1 + vx * t1, oy + uy * s1 + vy * t1, oz + uz * s1 + vz * t1);
                vertex(consumer, pose, viewProj, cam, ox + ux * s0 + vx * t1, oy + uy * s0 + vy * t1, oz + uz * s0 + vz * t1);
                // The same quad seen from the other side (the render type may cull back faces).
                vertex(consumer, pose, viewProj, cam, ox + ux * s0 + vx * t1, oy + uy * s0 + vy * t1, oz + uz * s0 + vz * t1);
                vertex(consumer, pose, viewProj, cam, ox + ux * s1 + vx * t1, oy + uy * s1 + vy * t1, oz + uz * s1 + vz * t1);
                vertex(consumer, pose, viewProj, cam, ox + ux * s1 + vx * t0, oy + uy * s1 + vy * t0, oz + uz * s1 + vz * t0);
                vertex(consumer, pose, viewProj, cam, ox + ux * s0 + vx * t0, oy + uy * s0 + vy * t0, oz + uz * s0 + vz * t0);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, Matrix4f viewProj, Vec3 cam, double x, double y, double z) {
        Vector4f clip = viewProj.transform(new Vector4f((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z), 1.0F));
        float w = Math.abs(clip.w) < 1.0E-4F ? 1.0E-4F : clip.w;
        float u = clip.x / w * 0.5F + 0.5F;
        // Render targets start at the bottom row.
        float v = 0.5F + clip.y / w * 0.5F;
        consumer.addVertex(pose, (float) x, (float) y, (float) z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 1, 0);
    }

    private static int depthConvention = Integer.MIN_VALUE;

    /**
     * Oblique near plane (E. Lengyel): the projection keeps only what lies behind the plane through {@code point} with
     * the {@code normal} (pointing away from the camera), seen from {@code camera}. Works for both depth conventions (-1..1 and 0..1); a reversed depth range is left alone.
     */
    private static Matrix4f oblique(Matrix4f projection, Matrix4f viewRotation, Vec3 camera, Vec3 normal, Vec3 point) {
        if (depthConvention == Integer.MIN_VALUE) {
            Vector4f near = projection.transform(new Vector4f(0, 0, -0.06F, 1));
            Vector4f far = projection.transform(new Vector4f(0, 0, -500F, 1));
            float nz = near.z / near.w;
            float fz = far.z / far.w;
            depthConvention = nz < -0.5F ? -1 : (nz < fz ? 0 : 1);
            LOGGER.info("portal view depth range: near {} far {} -> convention {}", nz, fz, depthConvention);
        }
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

    /**
     * The world behind the portal's opening as seen from the other end ({@link ViewWindow}); null while the eye is in
     * the portal's plane (walking through), where no such pyramid exists.
     */
    private static ViewWindow window(Vec3 eye, PortalBox from, BlockState fromState, Vec3 fromCenter, Vec3 toCenter, boolean turned,
                                     Vec3 cutNormal) {
        Vec3 faces = normal(fromState, from);
        double side = faces.dot(eye.subtract(fromCenter));
        if (Math.abs(side) < QUAD_OFFSET + 0.15) {
            return null;
        }
        // The opening where the picture is drawn (just in front of the portal block, on the eye's side), a little larger
        // to be safe.
        Vec3 passage = ViewPlace.passage(toCenter, cutNormal);
        Vec3 surface = fromCenter.add(faces.scale(Math.signum(side) * QUAD_OFFSET));
        AABB box = aabb(from).inflate(WINDOW_MARGIN);
        Vec3[] corners;
        if (faces.y != 0) {
            corners = new Vec3[] {new Vec3(box.minX, surface.y, box.minZ), new Vec3(box.maxX, surface.y, box.minZ),
                    new Vec3(box.maxX, surface.y, box.maxZ), new Vec3(box.minX, surface.y, box.maxZ)};
        } else if (faces.z != 0) {
            corners = new Vec3[] {new Vec3(box.minX, box.minY, surface.z), new Vec3(box.maxX, box.minY, surface.z),
                    new Vec3(box.maxX, box.maxY, surface.z), new Vec3(box.minX, box.maxY, surface.z)};
        } else {
            corners = new Vec3[] {new Vec3(surface.x, box.minY, box.minZ), new Vec3(surface.x, box.minY, box.maxZ),
                    new Vec3(surface.x, box.maxY, box.maxZ), new Vec3(surface.x, box.maxY, box.minZ)};
        }
        for (int i = 0; i < corners.length; i++) {
            corners[i] = ViewPlace.carry(corners[i], fromCenter, passage, turned);
        }
        return ViewWindow.of(ViewPlace.camera(eye, fromCenter, passage, turned), corners,
                ViewPlace.carry(surface, fromCenter, passage, turned), cutNormal,
                ViewPlace.cutPoint(toCenter, cutNormal));
    }

    /**
     * The sections of the grid around {@code pos} that lie in the frustum (and, if given, behind the opening), nearest
     * first; sections that still have to be built are handed to the builder.
     */
    private static List<SectionRenderDispatcher.RenderSection> gather(LevelRenderer levelRenderer, net.minecraft.client.renderer.culling.Frustum frustum,
                                                                      Vec3 pos, int radius, ViewWindow window) {
        net.minecraft.client.renderer.ViewArea area = ((net.mavenmc.portals.client.mixin.LevelRendererViewAccessor) levelRenderer)
                .truePortals$viewArea();
        int cx = net.minecraft.core.SectionPos.blockToSectionCoord(pos.x);
        int cz = net.minecraft.core.SectionPos.blockToSectionCoord(pos.z);
        net.minecraft.world.level.Level level = Minecraft.getInstance().level;
        int minY = net.minecraft.core.SectionPos.blockToSectionCoord(level.getMinY());
        int maxY = net.minecraft.core.SectionPos.blockToSectionCoord(level.getMaxY());
        double bottom = minY * 16.0;
        double top = maxY * 16.0 + 16;
        List<SectionRenderDispatcher.RenderSection> found = new ArrayList<>();
        for (int x = cx - radius; x <= cx + radius; x++) {
            for (int z = cz - radius; z <= cz + radius; z++) {
                double ox = x * 16.0;
                double oz = z * 16.0;
                // The whole column first: most columns lie beside the opening and need no look at their sections.
                if (window != null && !window.touches(ox, bottom, oz, ox + 16, top, oz + 16)) {
                    continue;
                }
                if (!frustum.isVisible(new AABB(ox, bottom, oz, ox + 16, top, oz + 16))) {
                    continue;
                }
                for (int y = minY; y <= maxY; y++) {
                    double oy = y * 16.0;
                    if (window != null && !window.touches(ox, oy, oz, ox + 16, oy + 16, oz + 16)) {
                        continue;
                    }
                    if (!frustum.isVisible(new AABB(ox, oy, oz, ox + 16, oy + 16, oz + 16))) {
                        continue;
                    }
                    long node = net.minecraft.core.SectionPos.asLong(x, y, z);
                    SectionRenderDispatcher.RenderSection section = ((net.mavenmc.portals.client.mixin.ViewAreaInvoker) area)
                            .truePortals$getRenderSection(node);
                    // The grid wraps around, so a slot can still hold a section of another position.
                    if (section != null && section.getSectionNode() == node) {
                        found.add(section);
                    }
                }
            }
        }
        found.sort(java.util.Comparator.comparingDouble(section -> section.getRenderOrigin().distToCenterSqr(pos)));
        compileMissing(found, level);
        return found;
    }

    private static void collectSections(LevelRenderer levelRenderer, PortalCamera camera, int renderDistance, ViewWindow window) {
        Vec3 pos = camera.position();
        int radius = Math.min(renderDistance, Math.min(MAX_SECTION_RADIUS, TruePortals.config().viewDistance()));
        List<SectionRenderDispatcher.RenderSection> found = gather(levelRenderer, camera.getCullFrustum(), pos, radius, window);
        lastSections = found.size();
        levelRenderer.visibleSections().addAll(found);
        for (SectionRenderDispatcher.RenderSection section : found) {
            if (section.getRenderOrigin().distToCenterSqr(pos) < 48 * 48) {
                levelRenderer.nearbyVisibleSections().add(section);
            }
        }
    }

    /**
     * After a seamless passage the game needs some pictures to work out anew which sections are visible from the new
     * place; until then the area around the player would be missing. For those pictures the sections in view are added
     * by hand (the ones the portal showed a moment ago are among them).
     */
    private static void fillMainSections(LevelRenderer levelRenderer, CameraRenderState main, int renderDistance) {
        List<SectionRenderDispatcher.RenderSection> found = gather(levelRenderer, main.cullFrustum, main.pos,
                Math.min(renderDistance, MAX_SECTION_RADIUS), null);
        java.util.Set<SectionRenderDispatcher.RenderSection> have = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        have.addAll(levelRenderer.visibleSections());
        java.util.Set<SectionRenderDispatcher.RenderSection> near = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        near.addAll(levelRenderer.nearbyVisibleSections());
        for (SectionRenderDispatcher.RenderSection section : found) {
            if (have.add(section)) {
                levelRenderer.visibleSections().add(section);
            }
            if (section.getRenderOrigin().distToCenterSqr(main.pos) < 48 * 48 && near.add(section)) {
                levelRenderer.nearbyVisibleSections().add(section);
            }
        }
    }

    /**
     * Vanilla builds (compiles) only the sections the player can see, so the area around the other portal stayed empty
     * from the player's side of view on (owner's test 2026-12-13: the window was cut off at a line, only sky behind it).
     * Hands sections that were never built, or changed since, to the builder like vanilla's extraction does
     * (LevelExtractor: dirty state, region copy, compileAsync); they appear from the next frames on.
     */
    private static void compileMissing(List<SectionRenderDispatcher.RenderSection> sections, net.minecraft.world.level.Level level) {
        net.minecraft.client.SectionUpdateTracker tracker = sectionTracker;
        if (tracker == null || !(level instanceof net.minecraft.client.multiplayer.ClientLevel clientLevel)) {
            return;
        }
        net.minecraft.client.renderer.chunk.RenderRegionCache cache = null;
        int scheduled = 0;
        for (SectionRenderDispatcher.RenderSection section : sections) {
            if (scheduled >= MAX_COMPILES_PER_FRAME) {
                return;
            }
            long node = section.getSectionNode();
            net.minecraft.client.SectionUpdateTracker.SectionDirtyState state = tracker.getDirtyState(node);
            if (state == null || state.getSectionNode() != node || !state.isDirty()) {
                continue;
            }
            if (section.getSectionMesh() == net.minecraft.client.renderer.chunk.CompiledSectionMesh.UNCOMPILED
                    && !tracker.hasAllNeighbors(clientLevel, node)) {
                continue;
            }
            if (cache == null) {
                cache = new net.minecraft.client.renderer.chunk.RenderRegionCache();
            }
            section.compileAsync(cache.createRegion(clientLevel, node));
            state.setNotDirty();
            scheduled++;
        }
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

    private static BlockState portalState(net.minecraft.world.level.Level level, PortalBox b) {
        return ViewPortals.state(level, b);
    }

    private static Vec3 normal(BlockState state, PortalBox b) {
        return ViewPortals.normal(state, b);
    }

    /** For the game test: where the portal camera stood in the last picture, and whether it was turned. */
    public static Vec3 lastCamera() {
        return lastCamera;
    }

    public static boolean lastTurned() {
        return lastTurned;
    }

    private static Vec3 lastCamera = Vec3.ZERO;
    private static boolean lastTurned;

    private static AABB aabb(PortalBox b) {
        return new AABB(b.minX(), b.minY(), b.minZ(), b.maxX() + 1, b.maxY() + 1, b.maxZ() + 1);
    }
}
