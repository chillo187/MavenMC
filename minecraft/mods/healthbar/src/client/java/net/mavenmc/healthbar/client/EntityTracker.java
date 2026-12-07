package net.mavenmc.healthbar.client;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.Iterator;
import net.mavenmc.healthbar.bar.Drain;
import net.mavenmc.healthbar.config.HealthBarConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Per-entity facts that need memory across frames: when it was last hurt, the drain trail, the cached line-of-sight
 * check, and the entity in the crosshair (looked for up to the configured range, not only the vanilla reach).
 */
public final class EntityTracker {
    /** Line of sight is checked again after this many ticks. */
    private static final int LOS_TICKS = 4;
    /** Entries not seen for this long are dropped. */
    private static final long FORGET_MILLIS = 30_000;
    private static final long NEVER = Long.MIN_VALUE / 4;

    static final class Tracked {
        final Drain drain = new Drain();
        /** "Never": far in the past, but without overflow in {@code now - lastHurt}. */
        long lastHurt = NEVER;
        float lastHealth = Float.NaN;
        long losTick = NEVER;
        boolean los;
        long seen;
    }

    private static final Int2ObjectOpenHashMap<Tracked> TRACKED = new Int2ObjectOpenHashMap<>();
    private static int hoveredId = -1;

    private EntityTracker() {
    }

    static Tracked get(LivingEntity entity, long now) {
        Tracked tracked = TRACKED.get(entity.getId());
        if (tracked == null) {
            tracked = new Tracked();
            TRACKED.put(entity.getId(), tracked);
        }
        tracked.seen = now;
        float health = entity.getHealth();
        if (entity.hurtTime > 0 || (!Float.isNaN(tracked.lastHealth) && health < tracked.lastHealth)) {
            tracked.lastHurt = now;
        }
        tracked.lastHealth = health;
        return tracked;
    }

    static boolean recentlyDamaged(Tracked tracked, LivingEntity entity, long now) {
        return entity.getHealth() < entity.getMaxHealth()
                && now - tracked.lastHurt <= HealthBarConfig.DAMAGED_SECONDS * 1000L;
    }

    static boolean lineOfSight(Tracked tracked, LivingEntity entity, Minecraft minecraft) {
        long tick = minecraft.level == null ? 0 : minecraft.level.getGameTime();
        if (tick - tracked.losTick >= LOS_TICKS || tick < tracked.losTick) {
            tracked.losTick = tick;
            tracked.los = minecraft.player != null && minecraft.player.hasLineOfSight(entity);
        }
        return tracked.los;
    }

    static boolean hovered(Entity entity) {
        return entity.getId() == hoveredId;
    }

    /** Entity id in the crosshair (client game test). */
    public static int hoveredId() {
        return hoveredId;
    }

    /** Once per tick: the crosshair target within the range, and forgetting old entries. */
    static void tick(Minecraft minecraft, HealthBarConfig config) {
        hoveredId = -1;
        Entity camera = minecraft.getCameraEntity();
        if (camera == null || minecraft.level == null) {
            TRACKED.clear();
            return;
        }
        if (config.enabled() && config.showHovered()) {
            hoveredId = pick(minecraft, camera, config.range());
        }
        long now = System.currentTimeMillis();
        for (Iterator<Tracked> it = TRACKED.values().iterator(); it.hasNext(); ) {
            if (now - it.next().seen > FORGET_MILLIS) {
                it.remove();
            }
        }
    }

    static void clear() {
        TRACKED.clear();
        hoveredId = -1;
    }

    /** The nearest living entity under the crosshair within {@code range} blocks that no block hides. */
    private static int pick(Minecraft minecraft, Entity camera, double range) {
        float partial = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        Vec3 eye = camera.getEyePosition(partial);
        HitResult block = camera.pick(range, partial, false);
        double reach = block.getType() == HitResult.Type.MISS ? range : block.getLocation().distanceTo(eye);
        Vec3 end = eye.add(camera.getViewVector(partial).scale(reach));
        AABB area = camera.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);
        int best = -1;
        double bestDistance = Double.MAX_VALUE;
        for (Entity candidate : minecraft.level.getEntities(camera, area,
                e -> e instanceof LivingEntity && !e.isSpectator() && e.isPickable())) {
            AABB box = candidate.getBoundingBox().inflate(candidate.getPickRadius());
            var hit = box.contains(eye) ? java.util.Optional.of(eye) : box.clip(eye, end);
            if (hit.isPresent()) {
                double distance = eye.distanceToSqr(hit.get());
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = candidate.getId();
                }
            }
        }
        return best;
    }
}
