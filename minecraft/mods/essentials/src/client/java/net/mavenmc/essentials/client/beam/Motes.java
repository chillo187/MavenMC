package net.mavenmc.essentials.client.beam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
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
 * sound of valuable items (as LootBeams 1.2.6). Runs once per client tick. In the glowing mode for shader packs
 * ({@link ShaderSupport}) the motes are not particles but glowing dots drawn with the item ({@link SoftBeam#submitMotes}),
 * which shader packs light up like the beam.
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
    private static final Map<ItemEntity, List<Mote>> OWN = new WeakHashMap<>();

    /** A glowing mote of the shader mode, in blocks from its item. */
    public static final class Mote {
        float x;
        float y;
        float z;
        float vx;
        float vy;
        float vz;
        int age;
        final int life;

        Mote(float x, float y, float z, float vx, float vy, float vz, int life) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
            this.life = life;
        }

        /** Position this frame, between the last and the next tick. */
        float x(float partialTick) {
            return this.x + this.vx * partialTick;
        }

        float y(float partialTick) {
            return this.y + this.vy * partialTick;
        }

        float z(float partialTick) {
            return this.z + this.vz * partialTick;
        }

        /** 1 while young, fading out over the last quarter of the life. */
        float strength() {
            return Math.min(1.0F, (this.life - this.age) / (this.life * 0.25F));
        }
    }

    private Motes() {
    }

    public static boolean glows(Particle particle) {
        return GLOWING.contains(particle);
    }

    /** The glowing motes of an item in the shader mode, or null. */
    public static List<Mote> own(ItemEntity item) {
        return OWN.get(item);
    }

    private static void moveOwn() {
        for (Iterator<List<Mote>> lists = OWN.values().iterator(); lists.hasNext(); ) {
            List<Mote> motes = lists.next();
            for (Iterator<Mote> it = motes.iterator(); it.hasNext(); ) {
                Mote mote = it.next();
                mote.x += mote.vx;
                mote.y += mote.vy;
                mote.z += mote.vz;
                mote.vx *= 0.96F;
                mote.vy *= 0.96F;
                mote.vz *= 0.96F;
                if (++mote.age >= mote.life) {
                    it.remove();
                }
            }
            if (motes.isEmpty()) {
                lists.remove();
            }
        }
    }

    public static void tick(Minecraft minecraft) {
        if (minecraft.level == null || minecraft.player == null) {
            OWN.clear();
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        moveOwn();
        boolean own = ShaderSupport.glowing();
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
            for (int i = 0; i < count && own; i++) {
                double angle = RANDOM.nextDouble() * Math.PI * 2.0;
                double radius = 0.2 + RANDOM.nextDouble() * 0.25;
                OWN.computeIfAbsent(item, key -> new ArrayList<>()).add(new Mote((float) (Math.cos(angle) * radius),
                        (float) (0.05 + RANDOM.nextDouble() * 0.2), (float) (Math.sin(angle) * radius), (float) RANDOM.nextGaussian() * 0.006F,
                        0.02F + (float) RANDOM.nextGaussian() * 0.004F, (float) RANDOM.nextGaussian() * 0.006F, 24 + RANDOM.nextInt(12)));
                spawned++;
            }
            for (int i = 0; i < count && !own; i++) {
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
