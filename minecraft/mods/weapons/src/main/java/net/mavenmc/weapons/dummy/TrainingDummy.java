package net.mavenmc.weapons.dummy;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Training dummy (owner request 2026-12-06): takes every hit like a mob (red flash, hurt sound, armour 0), reports
 * the damage to nearby players for the damage numbers and DPS display, and never dies – its health is refilled after
 * every hit. No equipment, no knockback, not pushable, solid. Removed by a sneaking creative player's punch or /kill.
 */
public class TrainingDummy extends LivingEntity {
    private static final double HEALTH = 1024.0;

    public TrainingDummy(EntityType<? extends TrainingDummy> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)
                || source.getDirectEntity() instanceof Player player && player.getAbilities().instabuild
                && player.isShiftKeyDown()) {
            playSound(SoundEvents.WOOL_BREAK, 1.0F, 1.0F);
            discard();
            return true;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected void actuallyHurt(ServerLevel level, DamageSource source, float amount) {
        float before = getHealth();
        super.actuallyHurt(level, source, amount);
        float dealt = before - getHealth();
        setHealth(getMaxHealth());
        if (dealt > 0.0F) {
            TrainingDummies.reportHit(this, dealt);
        }
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(TrainingDummies.ITEM);
    }

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }

    @Override
    public boolean canUseSlot(EquipmentSlot slot) {
        return false;
    }

    /** Solid like a boat or shulker: players and mobs can't walk through it (owner 2026-12-06). */
    @Override
    public boolean canBeCollidedWith(Entity entity) {
        return isAlive();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOL_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOL_BREAK;
    }
}
