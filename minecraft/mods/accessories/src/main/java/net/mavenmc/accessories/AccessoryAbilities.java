package net.mavenmc.accessories;

import eu.pb4.trinkets.api.TrinketsApi;
import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Behaviour of the {@link Ability abilities} (owner decision 2026-12-08). Logic and default values ported from
 * Artifacts by ochotonida (MIT, 26.1 branch: night vision goggles, snorkel, cloud in a bottle, panic necklace). Server
 * side is authoritative: the double jump request of a client is checked against the worn accessories and one jump per
 * air time.
 */
public final class AccessoryAbilities {
    /** Effect durations: long enough that the vanilla night vision never starts to flicker (under 10 s). */
    static final int NIGHT_VISION_TICKS = 13 * 20;
    static final int WATER_BREATHING_TICKS = 30 * 20;
    static final int PANIC_SPEED_TICKS = 8 * 20;
    static final int PANIC_COOLDOWN_TICKS = 2 * 20;

    private static final Map<LivingEntity, Long> PANIC_COOLDOWN = new WeakHashMap<>();
    private static final Map<Player, Boolean> DOUBLE_JUMP_USED = new WeakHashMap<>();

    private AccessoryAbilities() {
    }

    /** Whether the entity wears an accessory with this ability in a Trinkets slot. */
    public static boolean has(LivingEntity entity, Ability ability) {
        if (!(entity instanceof Player)) {
            return false;
        }
        return TrinketsApi.getAttachment(entity).findFirst(stack -> hasAbility(stack, ability)).isPresent();
    }

    static boolean hasAbility(ItemStack stack, Ability ability) {
        java.util.Set<Ability> abilities = abilitiesByItem().get(stack.getItem());
        return abilities != null && abilities.contains(ability);
    }

    /** Item -> abilities, built once after the items are registered (a lookup per worn stack, no loop per call). */
    private static Map<net.minecraft.world.item.Item, java.util.Set<Ability>> abilitiesByItem;

    private static Map<net.minecraft.world.item.Item, java.util.Set<Ability>> abilitiesByItem() {
        if (abilitiesByItem == null) {
            Map<net.minecraft.world.item.Item, java.util.Set<Ability>> map = new java.util.IdentityHashMap<>();
            for (Accessory accessory : Accessory.values()) {
                if (!accessory.abilities().isEmpty()) {
                    map.put(AccessoryItems.get(accessory), java.util.EnumSet.copyOf(accessory.abilities()));
                }
            }
            abilitiesByItem = map;
        }
        return abilitiesByItem;
    }

    static void register() {
        PayloadTypeRegistry.serverboundPlay().register(DoubleJumpPayload.TYPE, DoubleJumpPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DoubleJumpPayload.TYPE,
                (payload, context) -> tryDoubleJump(context.player()));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            boolean effects = server.getTickCount() % 10 == 0;
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                tick(player, effects);
            }
        });
        ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, baseDamage, damageTaken, blocked) -> {
            if (!blocked && damageTaken > 0) {
                onHurt(entity);
                AccessoryCombatAbilities.afterDamage(entity, source, damageTaken);
            }
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(AccessoryCombatAbilities::allowDamage);
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register(
                (entity, level) -> AccessoryCombatAbilities.onEntityLoad(entity));
    }

    /** Per tick: double jump reset on the ground, magnetism, antidote; every 10 ticks the lasting effects. */
    public static void tick(ServerPlayer player, boolean effects) {
        if (player.onGround() || player.onClimbable() || player.isInWater()) {
            DOUBLE_JUMP_USED.remove(player);
        }
        AccessoryWornAbilities.tick(player, effects);
        if (!effects) {
            return;
        }
        // Night vision while worn.
        keepEffect(player, MobEffects.NIGHT_VISION, has(player, Ability.NIGHT_VISION), NIGHT_VISION_TICKS, true);
        // Water breathing: refilled to 30 s while the head is above water, counts down while diving.
        boolean snorkel = has(player, Ability.WATER_BREATHING);
        keepEffect(player, MobEffects.WATER_BREATHING, snorkel, WATER_BREATHING_TICKS,
                !player.isEyeInFluid(FluidTags.WATER));
    }

    /**
     * Keeps an accessory effect up: refreshed while {@code refill}, removed when the accessory is taken off. Our
     * effects are marked "ambient" without particles, so a potion of the same effect is never removed.
     */
    private static void keepEffect(Player player, Holder<MobEffect> effect, boolean worn, int ticks, boolean refill) {
        MobEffectInstance current = player.getEffect(effect);
        boolean ours = current != null && current.isAmbient() && current.getAmplifier() == 0
                && current.getDuration() <= ticks;
        if (!worn) {
            if (ours) {
                player.removeEffect(effect);
            }
            return;
        }
        if (refill && (current == null || ours && current.getDuration() < ticks - 10)) {
            player.addEffect(new MobEffectInstance(effect, ticks, 0, true, false, true));
        }
    }

    /** Panic necklace: Speed I for 8 s after taking damage, at most every 2 s. */
    public static void onHurt(LivingEntity entity) {
        if (!has(entity, Ability.PANIC)) {
            return;
        }
        long now = entity.level().getGameTime();
        Long until = PANIC_COOLDOWN.get(entity);
        if (until != null && now < until) {
            return;
        }
        PANIC_COOLDOWN.put(entity, now + PANIC_COOLDOWN_TICKS);
        entity.addEffect(new MobEffectInstance(MobEffects.SPEED, PANIC_SPEED_TICKS, 0, false, false, true));
    }

    /** Server check of a double jump request: worn, in the air, not flying, once per air time. */
    public static boolean tryDoubleJump(ServerPlayer player) {
        if (player.onGround() || player.getAbilities().flying || player.isPassenger()
                || DOUBLE_JUMP_USED.containsKey(player) || !has(player, Ability.DOUBLE_JUMP)) {
            return false;
        }
        DOUBLE_JUMP_USED.put(player, true);
        doubleJump(player);
        player.awardStat(Stats.JUMP);
        player.causeFoodExhaustion(player.isSprinting() ? 0.2F : 0.05F);
        ServerLevel level = player.level();
        for (int i = 0; i < 20; i++) {
            double dx = player.getRandom().nextGaussian() * 0.02;
            double dy = player.getRandom().nextGaussian() * 0.02 + 0.20;
            double dz = player.getRandom().nextGaussian() * 0.02;
            level.sendParticles(ParticleTypes.POOF, player.getX(), player.getY(), player.getZ(), 1, dx, dy, dz, 0.15);
        }
        level.playSound(null, player, SoundEvents.WOOL_FALL, SoundSource.PLAYERS, 1,
                0.9F + player.getRandom().nextFloat() * 0.2F);
        return true;
    }

    /**
     * The jump itself (Artifacts {@code DoubleJump.jump}, cloud in a bottle values): upward speed 0.5 (+0.1 per jump
     * boost level), sprinting adds 25 % height and a forward push; the fall so far is forgiven. Runs on the client too
     * for an immediate response.
     */
    public static void doubleJump(Player player) {
        player.fallDistance = 0;
        double up = 0.5;
        MobEffectInstance jumpBoost = player.getEffect(MobEffects.JUMP_BOOST);
        if (jumpBoost != null) {
            up += 0.1 * (jumpBoost.getAmplifier() + 1);
        }
        double forward = 0;
        if (player.isSprinting()) {
            up *= 1.25;
            forward = 0.25;
        }
        Vec3 motion = player.getDeltaMovement();
        float yaw = player.getYRot() * Mth.DEG_TO_RAD;
        player.setDeltaMovement(motion.add(-Mth.sin(yaw) * forward, up - motion.y, Mth.cos(yaw) * forward));
        player.needsSync = true;
    }
}
