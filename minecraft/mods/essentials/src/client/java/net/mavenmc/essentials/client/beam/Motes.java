package net.mavenmc.essentials.client.beam;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.mavenmc.essentials.TrueEssentials;
import net.mavenmc.essentials.client.TrueEssentialsClient;
import net.mavenmc.essentials.config.BeamSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;

/**
 * Small lights in the beam colour that rise from items with a loot beam (port of Loot Beams by Vitral), and the drop
 * sound of valuable items (as LootBeams 1.2.6). Runs once per client tick.
 */
public final class Motes {
    /** Motes and sounds only within this distance (blocks). */
    private static final double RANGE_SQ = 24.0 * 24.0;
    /** Motes per tick at 100 %. */
    private static final int CAP = 24;
    /** A drop sound only for items that landed in their first two seconds (not for items found lying). */
    private static final int SOUND_AGE = 40;
    private static final SoundEvent DROP = SoundEvent.createVariableRangeEvent(TrueEssentials.id("loot_drop"));
    private static final Set<Particle> GLOWING = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<ItemEntity> SOUNDED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final RandomSource RANDOM = RandomSource.create();

    private Motes() {
    }

    public static boolean glows(Particle particle) {
        return GLOWING.contains(particle);
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null || minecraft.isPaused()) {
            return;
        }
        BeamSettings settings = TrueEssentialsClient.CONFIG.get().beams();
        float amount = settings.motes() / 100.0F;
        boolean sound = settings.dropSound();
        if (!settings.enabled() || amount <= 0 && !sound) {
            return;
        }
        int cap = amount > 1 ? Math.round(amount * CAP) : CAP;
        int spawned = 0;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!(entity instanceof ItemEntity item)) {
                continue;
            }
            double distanceSq = item.distanceToSqr(minecraft.player);
            if (distanceSq > RANGE_SQ) {
                continue;
            }
            int count = spawned >= cap ? 0 : count(amount);
            boolean landing = sound && item.onGround() && item.tickCount <= SOUND_AGE && !SOUNDED.contains(item);
            if (count == 0 && !landing) {
                continue;
            }
            Beams.Look look = Beams.look(item.getItem(), distanceSq);
            if (look.color() == 0) {
                continue;
            }
            if (landing) {
                SOUNDED.add(item);
                if (look.tier() > 0) {
                    minecraft.level.playLocalSound(item.getX(), item.getY(), item.getZ(), DROP, SoundSource.NEUTRAL, 0.6F,
                            0.9F + RANDOM.nextFloat() * 0.2F, false);
                }
            }
            for (int i = 0; i < count; i++) {
                double angle = RANDOM.nextDouble() * Math.PI * 2.0;
                double radius = 0.2 + RANDOM.nextDouble() * 0.25;
                Particle particle = minecraft.particleEngine.createParticle(new DustParticleOptions(look.color() & 0xFFFFFF, 0.55F),
                        item.getX() + Math.cos(angle) * radius, item.getY() + 0.05 + RANDOM.nextDouble() * 0.2,
                        item.getZ() + Math.sin(angle) * radius, 0.0, 0.03, 0.0);
                if (particle != null) {
                    particle.setLifetime(24 + RANDOM.nextInt(12));
                    GLOWING.add(particle);
                    spawned++;
                }
            }
        }
    }

    /** Motes of one item this tick: on average one every five ticks at 100 %. */
    private static int count(float amount) {
        if (amount <= 0) {
            return 0;
        }
        if (amount == 1.0F) {
            return RANDOM.nextInt(5) == 0 ? 1 : 0;
        }
        double expected = amount / 5.0;
        int count = (int) expected;
        if (RANDOM.nextDouble() < expected - count) {
            count++;
        }
        return count;
    }
}
