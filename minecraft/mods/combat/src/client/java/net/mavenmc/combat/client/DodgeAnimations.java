package net.mavenmc.combat.client;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.mavenmc.combat.dodge.DodgeMath;
import net.mavenmc.combat.config.CombatConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/**
 * Roll animations currently playing, by entity id (spec D12). Filled when the own player rolls and when the
 * server reports a roll of another player; read every frame by the player render mixins (no allocations there).
 * Client thread only. Start of the animation layer that later True Combat features build on.
 */
public final class DodgeAnimations {
    /** One playing roll: the entity's tick count at the start, the world direction and where the body faces. */
    private record Roll(int startTick, float directionX, float directionZ, float bodyYaw) {
    }

    private static final Identifier ROLL_FORWARD = Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "classic_roll_forward");
    private static final Identifier ROLL_BACKWARD = Identifier.fromNamespaceAndPath(CombatConfig.MOD_ID, "classic_roll_backward");
    private static final int FADE_TICKS = 2;

    private static final Int2ObjectOpenHashMap<Roll> ROLLS = new Int2ObjectOpenHashMap<>();
    private static int framesAnimated;

    private DodgeAnimations() {
    }

    /**
     * Starts the roll of an entity in the given world direction (unit vector): the forward roll, turned into
     * the roll direction, or its backward roll when the roll goes back (owner decision 2026-12-05).
     */
    public static void start(Entity entity, float directionX, float directionZ) {
        float yaw = entity.getYRot();
        boolean backward = DodgeMath.rollsBackward(directionX, directionZ, yaw);
        ROLLS.put(entity.getId(), new Roll(entity.tickCount, directionX, directionZ, DodgeMath.rollBodyYaw(directionX, directionZ, yaw)));
        // Third person only: in first person the roll would spin the held items through the view.
        CombatAnimations.play(entity, backward ? ROLL_BACKWARD : ROLL_FORWARD, FADE_TICKS, 1.0F, DodgeMath.ANIMATION_TICKS, true, false);
    }

    /** Where the body faces during the roll (yaw in degrees). */
    public static float bodyYaw(int entityId) {
        Roll roll = ROLLS.get(entityId);
        return roll == null ? 0 : roll.bodyYaw();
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
