package net.mavenmc.accessories;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Abilities that work while worn (S2, owner decision 2026-12-08). Logic and default values ported from Artifacts
 * (MIT): universal attractor ({@code MagnetismMobEffect}), antidote vessel ({@code CureEffects}), rooted boots
 * ({@code ReplenishHungerOnGrass}), cowboy hat ({@code DynamicAttributeModifier.MOUNT_SPEED}).
 */
public final class AccessoryWornAbilities {
    /** Magnetism V: range 5 blocks, at most 50 items per tick. */
    static final int MAGNET_RANGE = 5;
    static final int ANTIDOTE_MAX_TICKS = 5 * 20;
    static final int ANTIDOTE_COOLDOWN_TICKS = 2 * 20;
    static final int ROOTED_TICKS = 10 * 20;
    static final double MOUNT_SPEED_BONUS = 0.40;
    static final Identifier MOUNT_SPEED_ID = TrueAccessories.id("mount_speed");
    static final double SNOW_SPEED_BONUS = 0.30;
    static final Identifier SNOW_SPEED_ID = TrueAccessories.id("snow_speed");
    static final TagKey<Block> ROOTED_BOOTS_GRASS = TagKey.create(Registries.BLOCK, TrueAccessories.id("rooted_boots_grass"));

    private static final Map<ServerPlayer, Long> ANTIDOTE_COOLDOWN = new WeakHashMap<>();
    /** Mount that currently carries our speed modifier, per rider. */
    private static final Map<ServerPlayer, LivingEntity> BOOSTED_MOUNT = new WeakHashMap<>();

    private AccessoryWornAbilities() {
    }

    static void tick(ServerPlayer player, boolean everyTenTicks) {
        if (AccessoryAbilities.has(player, Ability.MAGNETISM)) {
            pullItems(player);
        }
        if (AccessoryAbilities.has(player, Ability.CURE_EFFECTS)) {
            cureEffects(player);
        }
        if (player.tickCount % ROOTED_TICKS == 0 && AccessoryAbilities.has(player, Ability.HUNGER_ON_GRASS)) {
            replenishHunger(player);
        }
        if (everyTenTicks) {
            updateMountSpeed(player);
        }
        updateSnowSpeed(player);
    }

    /** Snowshoes: +30 % movement speed while standing on snow (Artifacts movement_speed_on_snow, ON_SNOW). */
    public static void updateSnowSpeed(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        boolean apply = AccessoryAbilities.has(player, Ability.SNOW_SPEED) && isOnSnow(player);
        if (apply && !speed.hasModifier(SNOW_SPEED_ID)) {
            speed.addTransientModifier(new AttributeModifier(SNOW_SPEED_ID, SNOW_SPEED_BONUS,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        } else if (!apply && speed.hasModifier(SNOW_SPEED_ID)) {
            speed.removeModifier(SNOW_SPEED_ID);
        }
    }

    /** Artifacts EntityCondition.isOnSnow: in a snow layer, or on a block of the vanilla #snow tag. */
    public static boolean isOnSnow(LivingEntity entity) {
        if (!entity.onGround()) {
            return false;
        }
        net.minecraft.core.BlockPos below = entity.getBlockPosBelowThatAffectsMyMovement();
        if (entity.level().getBlockState(below.above()).is(net.minecraft.world.level.block.Blocks.SNOW)) {
            return true;
        }
        return entity.level().getBlockState(below).is(net.minecraft.tags.BlockTags.SNOW);
    }

    /** Universal attractor: pulls nearby items that are not on pick-up delay and were not thrown by the wearer. */
    public static void pullItems(ServerPlayer player) {
        Vec3 pos = player.position().add(0, 0.75, 0);
        List<ItemEntity> items = player.level().getEntitiesOfClass(ItemEntity.class, new AABB(pos, pos).inflate(MAGNET_RANGE));
        int pulled = 0;
        for (ItemEntity item : items) {
            if (!item.isAlive() || item.hasPickUpDelay() || item.getOwner() == player) {
                continue;
            }
            if (pulled++ > 50) {
                break;
            }
            Vec3 motion = pos.subtract(item.position().add(0, item.getBbHeight() / 2, 0));
            if (motion.length() > 1) {
                motion = motion.normalize();
            }
            item.setDeltaMovement(motion);
        }
    }

    /** Antidote vessel: harmful effects longer than 5 s are cut to 5 s (then a 2 s pause). */
    public static void cureEffects(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long until = ANTIDOTE_COOLDOWN.get(player);
        if (until != null && now < until) {
            return;
        }
        Map<Holder<MobEffect>, MobEffectInstance> tooLong = new HashMap<>();
        player.getActiveEffectsMap().forEach((effect, instance) -> {
            if (effect.value().getCategory() == MobEffectCategory.HARMFUL && !instance.isInfiniteDuration()
                    && !instance.endsWithin(ANTIDOTE_MAX_TICKS)) {
                tooLong.put(effect, instance);
            }
        });
        tooLong.forEach((effect, instance) -> {
            player.removeEffectNoUpdate(effect);
            player.addEffect(new MobEffectInstance(effect, ANTIDOTE_MAX_TICKS, instance.getAmplifier(),
                    instance.isAmbient(), instance.isVisible(), instance.showIcon()));
        });
        if (!tooLong.isEmpty()) {
            ANTIDOTE_COOLDOWN.put(player, now + ANTIDOTE_COOLDOWN_TICKS);
        }
    }

    /** Rooted boots: every 10 s +1 food (0.5 saturation) while standing on grass and hungry. */
    static boolean replenishHunger(ServerPlayer player) {
        if (!player.onGround() || !player.getFoodData().needsFood() || !player.getBlockStateOn().is(ROOTED_BOOTS_GRASS)) {
            return false;
        }
        player.getFoodData().eat(1, 0.5F);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EAT.value(),
                SoundSource.PLAYERS, 0.5F, 0.8F + player.getRandom().nextFloat() * 0.4F);
        return true;
    }

    /** Cowboy hat: +40 % movement speed for the mount the wearer controls; removed when dismounting or unequipping. */
    static void updateMountSpeed(ServerPlayer player) {
        LivingEntity mount = player.getVehicle() instanceof LivingEntity living && living.getControllingPassenger() == player
                && AccessoryAbilities.has(player, Ability.MOUNT_SPEED) ? living : null;
        LivingEntity previous = BOOSTED_MOUNT.get(player);
        if (previous != null && previous != mount) {
            AttributeInstance speed = previous.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.removeModifier(MOUNT_SPEED_ID);
            }
            BOOSTED_MOUNT.remove(player);
        }
        if (mount != null && previous != mount) {
            AttributeInstance speed = mount.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && !speed.hasModifier(MOUNT_SPEED_ID)) {
                speed.addTransientModifier(new AttributeModifier(MOUNT_SPEED_ID, MOUNT_SPEED_BONUS,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                BOOSTED_MOUNT.put(player, mount);
            }
        }
    }
}
