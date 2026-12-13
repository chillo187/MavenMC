package net.mavenmc.enchanting.effect;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * Last Stand and Counterguard (spec 3.5 #17, #20), both reacting after damage (Fabric event):
 * Last Stand gives Resistance II for 2/3/4 s when health drops to a quarter, then waits 60 s;
 * Counterguard gives Strength I for 1.5/3 s after a hit was blocked with the shield.
 */
public final class ArmorReactions {
    /** Game time from which Last Stand may trigger again, per entity (forgotten with the entity). */
    private static final Map<LivingEntity, Long> NEXT_LAST_STAND = new WeakHashMap<>();

    private ArmorReactions() {
    }

    public static void afterDamage(LivingEntity entity, DamageSource source, float taken, boolean blocked) {
        if (entity.level().isClientSide() || !entity.isAlive()) {
            return;
        }
        if (blocked) {
            int counter = TrueEnchantments.level(entity.getUseItem(), TrueEnchantments.COUNTERGUARD);
            if (counter > 0) {
                entity.addEffect(new MobEffectInstance(MobEffects.STRENGTH, EffectMath.counterguardTicks(counter), 0));
            }
        }
        int stand = TrueEnchantments.level(entity.getItemBySlot(EquipmentSlot.CHEST), TrueEnchantments.LAST_STAND);
        long now = entity.level().getGameTime();
        if (stand > 0 && taken > 0 && entity.getHealth() <= entity.getMaxHealth() * EffectMath.LAST_STAND_HEALTH
                && now >= NEXT_LAST_STAND.getOrDefault(entity, 0L)) {
            entity.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, EffectMath.lastStandTicks(stand), 1));
            NEXT_LAST_STAND.put(entity, now + EffectMath.LAST_STAND_COOLDOWN);
        }
    }
}
