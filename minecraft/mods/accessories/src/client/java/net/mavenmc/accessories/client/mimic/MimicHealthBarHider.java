package net.mavenmc.accessories.client.mimic;

import java.util.function.Predicate;
import net.mavenmc.accessories.mimic.Mimic;
import net.minecraft.world.entity.LivingEntity;

/**
 * Hides the health bar of a Mimic that still rests as a chest (owner request 2026-12-09), so it looks like a normal
 * chest until it is opened. Offered to True HealthBar through the Fabric entrypoint {@code true_healthbar:hide}
 * (requested from the True HealthBar chat) – no code dependency in either direction; without True HealthBar it is
 * never called.
 */
public final class MimicHealthBarHider implements Predicate<LivingEntity> {
    @Override
    public boolean test(LivingEntity entity) {
        return entity instanceof Mimic mimic && mimic.isResting();
    }
}
