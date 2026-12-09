package net.mavenmc.accessories;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;

/**
 * Damage-related abilities (S2, owner decision 2026-12-08), ported from Artifacts (MIT): obsidian skull
 * ({@code PostDamageEffect}), thorn pendant ({@code ThornsEffect}), fire gauntlet ({@code onAttackBurningLivingHurt}),
 * withered bracelet ({@code AttackEffect}), strider shoes and charm of sinking ({@code DamageImmunity}), kitty slippers
 * ({@code onEntityAdded} avoid goal). Melee = the attacker itself dealt the damage (no projectile), which also covers
 * True Combat's melee hits.
 */
public final class AccessoryCombatAbilities {
    static final float VAMPIRISM_RATIO = 0.20F;
    static final float VAMPIRISM_MAX_HEAL = 6;
    static final int OBSIDIAN_FIRE_RESISTANCE_TICKS = 30 * 20;
    static final int OBSIDIAN_COOLDOWN_TICKS = 60 * 20;
    static final double THORNS_CHANCE = 0.5;
    static final int THORNS_MIN = 2;
    static final int THORNS_MAX = 6;
    static final int THORNS_COOLDOWN_TICKS = 2 * 20;
    static final int FIRE_ATTACK_SECONDS = 8;
    static final double WITHER_CHANCE = 0.3;
    static final int WITHER_TICKS = 8 * 20;
    static final int WITHER_AMPLIFIER = 1;
    static final int WITHER_COOLDOWN_TICKS = 2 * 20;

    private static final TagKey<DamageType> IS_FIRE = tag("is_fire");
    private static final TagKey<DamageType> IS_FALL = tag("is_fall");
    private static final TagKey<DamageType> BURN_FROM_STEPPING = tag("burn_from_stepping");

    private static final Map<LivingEntity, Long> OBSIDIAN_COOLDOWN = new WeakHashMap<>();
    private static final Map<LivingEntity, Long> THORNS_COOLDOWN = new WeakHashMap<>();
    private static final Map<LivingEntity, Long> WITHER_COOLDOWN = new WeakHashMap<>();

    private AccessoryCombatAbilities() {
    }

    private static TagKey<DamageType> tag(String name) {
        return TagKey.create(Registries.DAMAGE_TYPE, Identifier.withDefaultNamespace(name));
    }

    /** Strider shoes: no hot-floor damage. Charm of sinking: no fall damage in water. */
    public static boolean allowDamage(LivingEntity entity, DamageSource source, float amount) {
        if (source.is(BURN_FROM_STEPPING) && AccessoryAbilities.has(entity, Ability.HOT_FLOOR_IMMUNITY)) {
            return false;
        }
        return !(source.is(IS_FALL) && entity.isInWater() && AccessoryAbilities.has(entity, Ability.SINKING));
    }

    public static void afterDamage(LivingEntity target, DamageSource source, float damageTaken) {
        long now = target.level().getGameTime();
        // Obsidian skull: fire resistance after fire damage.
        if (source.is(IS_FIRE) && AccessoryAbilities.has(target, Ability.FIRE_RESISTANCE_AFTER_BURN)
                && ready(OBSIDIAN_COOLDOWN, target, now, OBSIDIAN_COOLDOWN_TICKS)) {
            target.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, OBSIDIAN_FIRE_RESISTANCE_TICKS, 0, false, false, true));
        }
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
        if (attacker == null || attacker == target) {
            return;
        }
        // Thorn pendant: the wearer was attacked.
        if (attacker.attackable() && AccessoryAbilities.has(target, Ability.THORNS)
                && target.getRandom().nextDouble() < THORNS_CHANCE
                && ready(THORNS_COOLDOWN, target, now, THORNS_COOLDOWN_TICKS)) {
            int damage = THORNS_MIN + target.getRandom().nextInt(THORNS_MAX - THORNS_MIN + 1);
            attacker.hurt(target.damageSources().thorns(target), damage);
        }
        // Fire gauntlet and withered bracelet: the wearer hit something in melee.
        if (source.getDirectEntity() != attacker) {
            return;
        }
        if (!target.fireImmune() && AccessoryAbilities.has(attacker, Ability.FIRE_ATTACK)) {
            target.igniteForSeconds(FIRE_ATTACK_SECONDS);
        }
        if (AccessoryAbilities.has(attacker, Ability.WITHER_ATTACK) && attacker.getRandom().nextDouble() < WITHER_CHANCE
                && ready(WITHER_COOLDOWN, attacker, now, WITHER_COOLDOWN_TICKS)) {
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS, WITHER_AMPLIFIER, false, true, true), attacker);
        }
        // Vampire fangs: heal a share of the damage dealt (Artifacts DamageAbsorption: 20 %, at most 6 per hit).
        if (AccessoryAbilities.has(attacker, Ability.VAMPIRISM)) {
            float healed = Math.min(VAMPIRISM_MAX_HEAL, VAMPIRISM_RATIO * damageTaken);
            if (healed > 0) {
                attacker.heal(healed);
            }
        }
    }

    private static boolean ready(Map<LivingEntity, Long> cooldowns, LivingEntity entity, long now, int cooldown) {
        Long until = cooldowns.get(entity);
        if (until != null && now < until) {
            return false;
        }
        cooldowns.put(entity, now + cooldown);
        return true;
    }

    /** Kitty slippers: creepers flee from wearers (like from cats; Artifacts adds the same goal). */
    static void onEntityLoad(Entity entity) {
        if (entity instanceof Creeper creeper) {
            creeper.getGoalSelector().addGoal(3, new AvoidEntityGoal<>(creeper, Player.class,
                    target -> AccessoryAbilities.has(target, Ability.CREEPER_REPELLENT), 6, 1, 1.3,
                    target -> !(target instanceof Player player) || !player.isCreative() && !player.isSpectator()));
        }
    }
}
