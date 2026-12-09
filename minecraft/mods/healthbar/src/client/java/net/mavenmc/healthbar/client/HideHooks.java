package net.mavenmc.healthbar.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/**
 * Lets other mods hide health bars and damage numbers without a code dependency (request from True Accessories,
 * 2026-12-09: a resting Mimic shows no bar until it wakes). A mod declares a Fabric entrypoint
 * {@code "true_healthbar:hide"} of type {@code Predicate<LivingEntity>}; when any of them returns true for an
 * entity, True HealthBar draws neither its bar nor its damage numbers. A hook that throws is dropped (logged once).
 * Armor stands are always hidden.
 */
public final class HideHooks {
    public static final String ENTRYPOINT = "true_healthbar:hide";

    private static final List<Predicate<LivingEntity>> HOOKS = new ArrayList<>();
    private static final EntityType<?> ARMOR_STAND =
            BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("armor_stand"));

    private HideHooks() {
    }

    /** Reads the entrypoints once on client start. */
    @SuppressWarnings("unchecked")
    static void load() {
        HOOKS.clear();
        for (Predicate<?> hook : FabricLoader.getInstance().getEntrypoints(ENTRYPOINT, Predicate.class)) {
            HOOKS.add((Predicate<LivingEntity>) hook);
        }
        if (!HOOKS.isEmpty()) {
            TrueHealthBarClient.LOGGER.info("[true_healthbar] {} hide hook(s) loaded", HOOKS.size());
        }
    }

    /** Whether this entity gets no bar and no numbers: armor stands (owner rule 2026-12-09) or any hook says so. */
    public static boolean hidden(LivingEntity entity) {
        if (entity.getType() == ARMOR_STAND) {
            return true;
        }
        if (HOOKS.isEmpty()) {
            return false;
        }
        for (int i = 0; i < HOOKS.size(); i++) {
            Predicate<LivingEntity> hook = HOOKS.get(i);
            try {
                if (hook.test(entity)) {
                    return true;
                }
            } catch (RuntimeException e) {
                TrueHealthBarClient.LOGGER.warn("[true_healthbar] hide hook {} failed and is disabled: {}",
                        hook.getClass().getName(), e.toString());
                HOOKS.remove(i);
                i--;
            }
        }
        return false;
    }
}
