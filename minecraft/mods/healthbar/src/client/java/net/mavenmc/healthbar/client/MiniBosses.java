package net.mavenmc.healthbar.client;

import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.mavenmc.healthbar.config.HealthBarConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * Mini-boss bars (HB5, spec 24, idea of boyonk's Bossbar, client-side): strong mobs without a vanilla boss bar
 * (Warden, Elder Guardian, Ravager by default) get a boss bar in the chosen style while you fight them – from the
 * moment they are hurt or angry until 10 seconds after the last of it, within 48 blocks. Their head bar is hidden
 * meanwhile. At most three at a time, nearest first.
 */
public final class MiniBosses {
    static final double RANGE = 48.0;
    static final long FIGHT_MILLIS = HealthBarConfig.DAMAGED_SECONDS * 1000L;
    private static final int MAX = 3;

    private static final List<LivingEntity> ACTIVE = new ArrayList<>(MAX);
    private static final Int2LongOpenHashMap LAST_FIGHT = new Int2LongOpenHashMap();
    private static final Int2FloatOpenHashMap LAST_HEALTH = new Int2FloatOpenHashMap();
    private static Set<String> ids = Set.of();
    private static String idsSource;

    private MiniBosses() {
    }

    /** Once per tick: which mini-bosses show a boss bar. */
    static void tick(Minecraft minecraft, HealthBarConfig config) {
        ACTIVE.clear();
        if (!config.miniBoss() || minecraft.level == null || minecraft.player == null) {
            LAST_FIGHT.clear();
            LAST_HEALTH.clear();
            return;
        }
        if (!config.miniBossList().equals(idsSource)) {
            idsSource = config.miniBossList();
            ids = config.miniBossIds();
        }
        long now = System.currentTimeMillis();
        double rangeSq = RANGE * RANGE;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!(entity instanceof LivingEntity living) || !living.isAlive()
                    || living.distanceToSqr(minecraft.player) > rangeSq
                    || !ids.contains(BuiltInRegistries.ENTITY_TYPE.getKey(living.getType()).toString())
                    || HideHooks.hidden(living)) {
                continue;
            }
            int id = living.getId();
            float health = living.getHealth();
            float before = LAST_HEALTH.getOrDefault(id, Float.NaN);
            LAST_HEALTH.put(id, health);
            boolean fighting = living.hurtTime > 0 || (!Float.isNaN(before) && health < before)
                    || living instanceof Mob mob && mob.isAggressive();
            if (fighting) {
                LAST_FIGHT.put(id, now);
            }
            if (now - LAST_FIGHT.getOrDefault(id, Long.MIN_VALUE / 4) <= FIGHT_MILLIS) {
                ACTIVE.add(living);
            }
        }
        ACTIVE.sort((a, b) -> Double.compare(a.distanceToSqr(minecraft.player), b.distanceToSqr(minecraft.player)));
        while (ACTIVE.size() > MAX) {
            ACTIVE.removeLast();
        }
        if (LAST_HEALTH.size() > 256) {
            LAST_HEALTH.clear();
            LAST_FIGHT.clear();
        }
    }

    /** Mini-bosses showing a boss bar now, nearest first. */
    static List<LivingEntity> active() {
        return ACTIVE;
    }

    /** Whether this entity shows a mini-boss bar (its head bar is hidden then). */
    static boolean isActive(LivingEntity entity) {
        for (int i = 0; i < ACTIVE.size(); i++) {
            if (ACTIVE.get(i) == entity) {
                return true;
            }
        }
        return false;
    }

    /** Number of mini-boss bars (client game test). */
    public static int count() {
        return ACTIVE.size();
    }

    static void clear() {
        ACTIVE.clear();
        LAST_FIGHT.clear();
        LAST_HEALTH.clear();
    }
}
