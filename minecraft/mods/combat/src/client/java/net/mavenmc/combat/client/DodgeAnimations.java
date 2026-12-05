package net.mavenmc.combat.client;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.mavenmc.combat.dodge.DodgeMath;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

/**
 * Roll animations currently playing, by entity id (spec D12). Filled when the own player rolls and when the
 * server reports a roll of another player; read every frame by the player render mixins (no allocations there).
 * Client thread only. Start of the animation layer that later True Combat features build on.
 */
public final class DodgeAnimations {
    /** One playing roll: the entity's tick count at the start and the world direction. */
    private record Roll(int startTick, float directionX, float directionZ) {
    }

    private static final Int2ObjectOpenHashMap<Roll> ROLLS = new Int2ObjectOpenHashMap<>();
    private static int framesAnimated;

    private DodgeAnimations() {
    }

    /** Starts the roll animation of an entity in the given world direction (unit vector). */
    public static void start(Entity entity, float directionX, float directionZ) {
        ROLLS.put(entity.getId(), new Roll(entity.tickCount, directionX, directionZ));
    }

    /** Starts the roll animation of the entity with this id, if the client knows it. */
    public static void start(Minecraft minecraft, int entityId, float directionX, float directionZ) {
        if (minecraft.level != null) {
            Entity entity = minecraft.level.getEntity(entityId);
            if (entity != null) {
                start(entity, directionX, directionZ);
            }
        }
    }

    /**
     * Progress of the roll of an entity (0 to 1), or a negative value if it is not rolling.
     *
     * @param ageInTicks the entity's tick count plus the partial tick, as in its render state
     */
    public static float progress(int entityId, float ageInTicks) {
        Roll roll = ROLLS.get(entityId);
        if (roll == null) {
            return -1;
        }
        float progress = (ageInTicks - roll.startTick()) / DodgeMath.ANIMATION_TICKS;
        return progress >= 0 && progress < 1 ? progress : -1;
    }

    public static float directionX(int entityId) {
        Roll roll = ROLLS.get(entityId);
        return roll == null ? 0 : roll.directionX();
    }

    public static float directionZ(int entityId) {
        Roll roll = ROLLS.get(entityId);
        return roll == null ? 0 : roll.directionZ();
    }

    /** Forgets finished rolls (once per client tick). */
    public static void tick(Minecraft minecraft) {
        if (ROLLS.isEmpty()) {
            return;
        }
        if (minecraft.level == null) {
            ROLLS.clear();
            return;
        }
        ROLLS.int2ObjectEntrySet().removeIf(entry -> {
            Entity entity = minecraft.level.getEntity(entry.getIntKey());
            return entity == null || entity.tickCount - entry.getValue().startTick() > DodgeMath.ANIMATION_TICKS + 1;
        });
    }

    public static void clear() {
        ROLLS.clear();
    }

    /** Called by the render mixin for every frame in which a body was rotated; for the client game test. */
    public static void countFrame() {
        framesAnimated++;
    }

    public static int framesAnimated() {
        return framesAnimated;
    }
}
