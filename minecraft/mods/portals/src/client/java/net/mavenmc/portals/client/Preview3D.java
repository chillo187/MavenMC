package net.mavenmc.portals.client;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.mavenmc.portals.color.PortalColor;
import net.mavenmc.portals.style.PortalParticle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3x2f;

/**
 * Turning 3D preview of a portal in the designers (owner feedback 2026-12-12): frame blocks and portal surface with
 * their real textures, slowly rotating, zoomable, with the chosen particles in their colour. Drawn with the normal GUI
 * sprites: in a parallel (orthographic) view every block face is a parallelogram, so each face is one sprite under an
 * affine 2D transform; faces are sorted back to front and the hidden ones skipped. No extra render pass needed.
 */
final class Preview3D {
    private static final int BACKGROUND = 0xFF1B1B24;
    private static final float PITCH = (float) Math.toRadians(24);
    private static final long TURN_MS = 16000;
    private static final int LIFE_MS = 1600;

    /** What to show: the portal cells (u right, v up / v away for lying portals), frame and surface look, particles. */
    /** Which cells (u right, v up) are portal surface. */
    interface Mask {
        boolean portalAt(int u, int v);
    }

    record Model(Mask mask, int width, int height, boolean lying, Block frame, BlockState surface,
                 PortalParticle particle, PortalColor particleColor) {
    }

    private record Face(float depth, float x, float y, float ax, float ay, float bx, float by, TextureAtlasSprite sprite, int color) {
    }

    private Preview3D() {
    }

    static void draw(GuiGraphicsExtractor graphics, int x, int y, int w, int h, Model model, float zoom) {
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF373737);
        graphics.fill(x, y, x + w, y + h, BACKGROUND);
        // Cells in world-like coordinates: upright portals stand in the x/y plane, lying ones in the x/z plane.
        List<int[]> portal = new ArrayList<>();
        Set<Long> frame = new HashSet<>();
        for (int v = -1; v <= model.height(); v++) {
            for (int u = -1; u <= model.width(); u++) {
                if (model.mask().portalAt(u, v)) {
                    portal.add(cell(model, u, v));
                } else if (nextTo(model.mask(), u, v)) {
                    int[] c = cell(model, u, v);
                    frame.add(key(c[0], c[1], c[2]));
                }
            }
        }
        float cx = model.width() / 2.0F;
        float cy = model.lying() ? 0.5F : model.height() / 2.0F;
        float cz = model.lying() ? model.height() / 2.0F : 0.5F;
        float size = Math.max(model.width() + 2, model.height() + 2);
        float scale = Math.min(w, h) / (size * 1.35F) * zoom;
        float yaw = (float) ((System.currentTimeMillis() % TURN_MS) / (double) TURN_MS * Math.PI * 2);
        Projection p = new Projection(yaw, x + w / 2.0F, y + h / 2.0F, scale, cx, cy, cz);

        List<Face> faces = new ArrayList<>();
        TextureAtlasSprite frameSprite = blockSprite(model.frame().defaultBlockState());
        for (long k : frame) {
            int bx = (int) (k >> 42) - 1024;
            int by = (int) ((k >> 21) & 0x1FFFFF) - 1024;
            int bz = (int) (k & 0x1FFFFF) - 1024;
            addCube(faces, p, frame, bx, by, bz, frameSprite);
        }
        TextureAtlasSprite surfaceSprite = blockSprite(model.surface());
        for (int[] c : portal) {
            if (model.lying()) {
                face(faces, p, c[0], c[1] + 0.5F, c[2], 1, 0, 0, 0, 0, 1, surfaceSprite, 0xD8FFFFFF, true);
            } else {
                face(faces, p, c[0], c[1] + 1, c[2] + 0.5F, 1, 0, 0, 0, -1, 0, surfaceSprite, 0xD8FFFFFF, true);
            }
        }
        faces.sort((a, b) -> Float.compare(a.depth(), b.depth()));
        // Particles on top of everything, so they are always visible in the small preview.
        List<Face> particles = new ArrayList<>();
        addParticles(particles, p, model, portal, scale);
        particles.sort((a, b) -> Float.compare(a.depth(), b.depth()));
        faces.addAll(particles);

        graphics.enableScissor(x, y, x + w, y + h);
        var pose = graphics.pose();
        for (Face f : faces) {
            pose.pushMatrix();
            pose.mul(new Matrix3x2f(f.ax() / 16.0F, f.ay() / 16.0F, f.bx() / 16.0F, f.by() / 16.0F, f.x(), f.y()));
            if (f.sprite() != null) {
                graphics.blitSprite(RenderPipelines.GUI_TEXTURED, f.sprite(), 0, 0, 16, 16, f.color());
            } else {
                graphics.fill(0, 0, 16, 16, f.color());
            }
            pose.popMatrix();
        }
        graphics.disableScissor();
    }

    private static int[] cell(Model model, int u, int v) {
        return model.lying() ? new int[] {u, 0, v} : new int[] {u, v, 0};
    }

    private static boolean nextTo(Mask mask, int u, int v) {
        for (int du = -1; du <= 1; du++) {
            for (int dv = -1; dv <= 1; dv++) {
                if ((du != 0 || dv != 0) && mask.portalAt(u + du, v + dv)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 1024) << 42) | ((long) (y + 1024) << 21) | (z + 1024);
    }

    /** Parallel view: turn around the vertical axis, then tilt so the top is seen. */
    private record Projection(float yaw, float sx, float sy, float scale, float cx, float cy, float cz) {
        float[] apply(float x, float y, float z) {
            float px = x - cx;
            float py = y - cy;
            float pz = z - cz;
            float cos = (float) Math.cos(yaw);
            float sin = (float) Math.sin(yaw);
            float x1 = px * cos + pz * sin;
            float z1 = -px * sin + pz * cos;
            float y2 = py * (float) Math.cos(PITCH) - z1 * (float) Math.sin(PITCH);
            float z2 = py * (float) Math.sin(PITCH) + z1 * (float) Math.cos(PITCH);
            return new float[] {sx + x1 * scale, sy - y2 * scale, z2};
        }

        /** Depth of a direction (normal): > 0 faces the viewer. */
        float facing(float nx, float ny, float nz) {
            float cos = (float) Math.cos(yaw);
            float sin = (float) Math.sin(yaw);
            float z1 = -nx * sin + nz * cos;
            return ny * (float) Math.sin(PITCH) + z1 * (float) Math.cos(PITCH);
        }
    }

    private static void addCube(List<Face> faces, Projection p, Set<Long> solid, int x, int y, int z, TextureAtlasSprite s) {
        // {neighbour dx, dy, dz, corner x, y, z, edge a, edge b, shade}
        if (!solid.contains(key(x, y + 1, z)) && p.facing(0, 1, 0) > 0) {
            face(faces, p, x, y + 1, z, 1, 0, 0, 0, 0, 1, s, shade(1.0F), false);
        }
        if (!solid.contains(key(x, y - 1, z)) && p.facing(0, -1, 0) > 0) {
            face(faces, p, x, y, z + 1, 1, 0, 0, 0, 0, -1, s, shade(0.5F), false);
        }
        if (!solid.contains(key(x, y, z - 1)) && p.facing(0, 0, -1) > 0) {
            face(faces, p, x + 1, y + 1, z, -1, 0, 0, 0, -1, 0, s, shade(0.8F), false);
        }
        if (!solid.contains(key(x, y, z + 1)) && p.facing(0, 0, 1) > 0) {
            face(faces, p, x, y + 1, z + 1, 1, 0, 0, 0, -1, 0, s, shade(0.8F), false);
        }
        if (!solid.contains(key(x - 1, y, z)) && p.facing(-1, 0, 0) > 0) {
            face(faces, p, x, y + 1, z, 0, 0, 1, 0, -1, 0, s, shade(0.6F), false);
        }
        if (!solid.contains(key(x + 1, y, z)) && p.facing(1, 0, 0) > 0) {
            face(faces, p, x + 1, y + 1, z + 1, 0, 0, -1, 0, -1, 0, s, shade(0.6F), false);
        }
    }

    private static int shade(float brightness) {
        int c = Math.round(255 * brightness);
        return 0xFF000000 | c << 16 | c << 8 | c;
    }

    private static void face(List<Face> faces, Projection p, float x, float y, float z, float ax, float ay, float az,
                             float bx, float by, float bz, TextureAtlasSprite sprite, int color, boolean surface) {
        float[] o = p.apply(x, y, z);
        float[] a = p.apply(x + ax, y + ay, z + az);
        float[] b = p.apply(x + bx, y + by, z + bz);
        float[] c = p.apply(x + (ax + bx) / 2, y + (ay + by) / 2, z + (az + bz) / 2);
        float ex = a[0] - o[0];
        float ey = a[1] - o[1];
        float fx = b[0] - o[0];
        float fy = b[1] - o[1];
        if (ex * fy - ey * fx < 0) {
            // Seen from behind (only the two-sided portal surface): mirror it so it is not drawn inside out.
            o = a;
            ex = -ex;
            ey = -ey;
        }
        // Translucent surfaces are drawn a hair later than frame faces at the same depth.
        faces.add(new Face(c[2] + (surface ? 0.001F : 0), o[0], o[1], ex, ey, fx, fy, sprite, color));
    }

    /** The particles, computed from the clock: rising, falling or drifting through the portal cells. */
    private static void addParticles(List<Face> faces, Projection p, Model model, List<int[]> cells, float scale) {
        if (cells.isEmpty()) {
            return;
        }
        TextureAtlasSprite sprite = particleSprite(model.particle());
        int rgb = model.particleColor() == PortalColor.VANILLA ? PreviewParticles.defaultColor(model.particle())
                : 0xFF000000 | Math.round(model.particleColor().red() * 255) << 16 | Math.round(model.particleColor().green() * 255) << 8
                        | Math.round(model.particleColor().blue() * 255);
        int count = Math.min(48, Math.max(12, cells.size() * 2));
        long now = System.currentTimeMillis();
        float size = Math.max(5.0F, scale * 0.45F);
        for (int k = 0; k < count; k++) {
            long clock = now + k * 613L;
            long cycle = clock / LIFE_MS;
            float t = (clock % LIFE_MS) / (float) LIFE_MS;
            long hash = PreviewParticles.mix(cycle * 31 + k);
            int[] c = cells.get((int) Math.floorMod(hash, (long) cells.size()));
            float fx = ((hash >>> 8) & 0xFF) / 255.0F;
            float fy = ((hash >>> 16) & 0xFF) / 255.0F;
            float fz = ((hash >>> 24) & 0xFF) / 255.0F;
            float drift = (((hash >>> 32) & 0xFF) / 255.0F - 0.5F) * 0.8F;
            float dy = switch (PreviewParticles.motion(model.particle())) {
                case RISE -> t * 1.2F;
                case FALL -> -t * 1.2F;
                case DRIFT -> drift * t;
            };
            float px = c[0] + fx + drift * t;
            float py = c[1] + fy + dy;
            float pz = c[2] + (model.lying() ? fz : 0.3F + fz * 0.4F);
            float[] s = p.apply(px, py, pz);
            int alpha = Math.round(Math.min(1.0F, (1.0F - t) * 1.6F) * 255);
            faces.add(new Face(s[2] + 0.002F, s[0] - size / 2, s[1] - size / 2, size, 0, 0, size, sprite,
                    alpha << 24 | (rgb & 0xFFFFFF)));
        }
    }

    static TextureAtlasSprite blockSprite(BlockState state) {
        return Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite();
    }

    static TextureAtlasSprite particleSprite(PortalParticle particle) {
        AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
        if (!(texture instanceof TextureAtlas atlas)) {
            return null;
        }
        TextureAtlasSprite sprite = atlas.getSprite(Identifier.withDefaultNamespace(PreviewParticles.spriteName(particle)));
        if (sprite == atlas.missingSprite()) {
            sprite = atlas.getSprite(Identifier.withDefaultNamespace("generic_2"));
        }
        return sprite == atlas.missingSprite() ? null : sprite;
    }
}
