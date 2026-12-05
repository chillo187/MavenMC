package net.mavenmc.combat.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.mavenmc.combat.TrueCombat;
import net.mavenmc.combat.attack.Swings;
import net.mavenmc.combat.config.CombatConfig;
import net.mavenmc.combat.network.CombatRulesPayload;
import net.mavenmc.combat.weapon.AttackPhase;
import net.mavenmc.combat.weapon.Trail;
import net.mavenmc.combat.weapon.WeaponTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Weapon trails (phase C6, Epic Fight's swing trail): while an attack animation's trail window runs, a light streak
 * follows the blade – between the weapon type's two trail points in the frame of the weapon joint – and fades after
 * the weapon type's lifetime. The blade path comes from the recorded swing (the same data as the hit boxes), so the
 * trail matches the hits. Client setting {@code weaponTrails}; drawn with the player model (third person).
 *
 * <p>The trail is kept in the player's frame: older pieces are moved back by the root motion since then, so they
 * stay where the blade was while the attack steps forward.
 */
public final class WeaponTrails extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "textures/effect/weapon_trail.png");
    private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucentEmissive(TEXTURE);
    private static final int FULL_BRIGHT = 0xF000F0;
    /** Vanilla player models are drawn at 15/16 size (AvatarRenderer). */
    private static final float PLAYER_SCALE = 0.9375F;
    /** Height of the layer origin above the feet in model units (LivingEntityRenderer translates by −1.501). */
    private static final float MODEL_ORIGIN = 1.501F;
    private static final Map<Integer, List<Job>> JOBS = new HashMap<>();
    private static int piecesDrawn;
    /** Recent preparation times per player and frame in nanoseconds (benchmark). */
    private static final long[] SUBMIT_NANOS = new long[256];
    private static int submits;

    /** One running animation with trails: its start (entity age in ticks), speed and the trail style per hand. */
    private record Job(Swings.Swing swing, int startAge, float speed, Optional<Trail> main, Optional<Trail> off) {
        float end() {
            float end = 0.0F;
            for (Swings.Trail trail : swing.trails()) {
                Optional<Trail> style = trail.joint() == AttackPhase.Joint.TOOL_L ? off : main;
                int lifetime = trail.lifetime() > 0 ? trail.lifetime() : style.map(Trail::lifetime).orElse(0);
                end = Math.max(end, trail.end() + lifetime * speed / 20.0F);
            }
            return end;
        }
    }

    public WeaponTrails(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    /** Starts the trails of an attack animation (called whenever an attack animation starts on a player). */
    static void start(Entity entity, Identifier animation, float speed) {
        if (!(entity instanceof LivingEntity living) || !TrueCombat.config().weaponTrails()) {
            return;
        }
        Optional<Swings.Swing> swing = Swings.get(animation).filter(s -> !s.trails().isEmpty());
        if (swing.isEmpty()) {
            JOBS.remove(entity.getId()); // a new attack without trails ends the old trail
            return;
        }
        Job job = new Job(swing.get(), living.tickCount, speed, style(living, living.getMainHandItem()), style(living, living.getOffhandItem()));
        JOBS.computeIfAbsent(entity.getId(), id -> new ArrayList<>()).add(job);
    }

    private static Optional<Trail> style(LivingEntity living, ItemStack stack) {
        CombatRulesPayload rules = AttackClient.rules();
        return WeaponTypes.of(living.level().registryAccess(), stack, rules != null && rules.weaponTypesByName())
                .flatMap(holder -> holder.value().trail());
    }

    /** Forgets all trails (disconnect). */
    static void clear() {
        JOBS.clear();
    }

    /** Median time per player and frame spent preparing trails, in milliseconds (client game test benchmark). */
    public static double medianMillis() {
        int count = Math.min(submits, SUBMIT_NANOS.length);
        if (count == 0) {
            return 0.0;
        }
        long[] sorted = java.util.Arrays.copyOf(SUBMIT_NANOS, count);
        java.util.Arrays.sort(sorted);
        return sorted[count / 2] / 1_000_000.0;
    }

    /** Trail pieces drawn so far (client game test). */
    public static int piecesDrawn() {
        return piecesDrawn;
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
        List<Job> jobs = JOBS.get(state.id);
        if (jobs == null) {
            return;
        }
        if (!TrueCombat.config().weaponTrails()) {
            JOBS.remove(state.id);
            return;
        }
        long started = System.nanoTime();
        float age = state.ageInTicks;
        float scale = PLAYER_SCALE * state.scale;
        for (Iterator<Job> it = jobs.iterator(); it.hasNext(); ) {
            Job job = it.next();
            float now = Math.max(0.0F, (age - job.startAge()) * job.speed() / 20.0F);
            if (now > job.end() || age < job.startAge() - 1) {
                it.remove();
                continue;
            }
            for (Swings.Trail trail : job.swing().trails()) {
                Optional<Trail> style = trail.joint() == AttackPhase.Joint.TOOL_L ? job.off() : job.main();
                style.ifPresent(s -> draw(poseStack, collector, job, trail, s, now, scale));
            }
        }
        if (jobs.isEmpty()) {
            JOBS.remove(state.id);
        }
        SUBMIT_NANOS[submits++ % SUBMIT_NANOS.length] = System.nanoTime() - started;
    }

    /** Draws one trail as a strip of quads from its oldest visible piece to the newest. */
    private static void draw(PoseStack poseStack, SubmitNodeCollector collector, Job job, Swings.Trail trail, Trail style,
                             float now, float scale) {
        int lifetime = trail.lifetime() > 0 ? trail.lifetime() : style.lifetime();
        int interpolations = trail.interpolations() > 0 ? trail.interpolations() : style.interpolations();
        float lifeSeconds = lifetime * job.speed() / 20.0F; // animation time a piece stays visible
        float step = 0.05F * job.speed() / interpolations; // animation time between two pieces
        float newest = Math.min(now, trail.end());
        float oldest = Math.max(trail.start(), now - lifeSeconds);
        if (newest <= oldest) {
            return;
        }
        List<float[]> pieces = new ArrayList<>();
        double[] rootNow = job.swing().rootAt(now);
        for (float t = oldest; ; t += step) {
            float time = Math.min(t, newest);
            double[] joint = job.swing().jointAt(trail.joint(), time);
            if (joint == null) {
                return;
            }
            double[] root = job.swing().rootAt(time);
            // Older pieces stay behind by the horizontal root motion since then (the player stepped on).
            double shiftX = root[0] - rootNow[0];
            double shiftZ = root[2] - rootNow[2];
            float[] begin = toModel(point(joint, style.begin()), shiftX, shiftZ, scale);
            float[] end = toModel(point(joint, style.end()), shiftX, shiftZ, scale);
            float alpha = 1.0F - (now - time) / lifeSeconds;
            pieces.add(new float[]{begin[0], begin[1], begin[2], end[0], end[1], end[2], Math.clamp(alpha, 0.0F, 1.0F)});
            if (time >= newest) {
                break;
            }
        }
        if (pieces.size() < 2) {
            return;
        }
        List<Integer> color = style.color();
        int r = color.get(0);
        int g = color.get(1);
        int b = color.get(2);
        piecesDrawn += pieces.size();
        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, consumer) -> {
            for (int i = 0; i + 1 < pieces.size(); i++) {
                float[] a = pieces.get(i);
                float[] c = pieces.get(i + 1);
                float u0 = (float) i / (pieces.size() - 1);
                float u1 = (float) (i + 1) / (pieces.size() - 1);
                vertex(consumer, pose, a[0], a[1], a[2], r, g, b, a[6], u0, 0.0F);
                vertex(consumer, pose, a[3], a[4], a[5], r, g, b, a[6], u0, 1.0F);
                vertex(consumer, pose, c[3], c[4], c[5], r, g, b, c[6], u1, 1.0F);
                vertex(consumer, pose, c[0], c[1], c[2], r, g, b, c[6], u1, 0.0F);
            }
        });
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, float x, float y, float z, int r, int g, int b,
                               float alpha, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(r, g, b, Math.round(alpha * 255)).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0.0F, -1.0F, 0.0F); // model space is upside down: this points up
    }

    /** A point given in the joint's frame, in the player's frame (x left, y up, z forward, blocks; row-major 3×3 + origin). */
    private static double[] point(double[] joint, Vec3 local) {
        double[] out = new double[3];
        for (int row = 0; row < 3; row++) {
            out[row] = joint[9 + row] + joint[row * 3] * local.x + joint[row * 3 + 1] * local.y + joint[row * 3 + 2] * local.z;
        }
        return out;
    }

    /** Player frame (blocks, feet at the origin) to the model space of render layers (x left, y down, z backwards). */
    private static float[] toModel(double[] p, double shiftX, double shiftZ, float scale) {
        return new float[]{(float) ((p[0] + shiftX) / scale), (float) (MODEL_ORIGIN - p[1] / scale), (float) (-(p[2] + shiftZ) / scale)};
    }
}
