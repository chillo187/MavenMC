package net.mavenmc.monsters.mudblaze;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Mud Blaze (working name; owner 2026-12-13): a blaze made of earth - the original blaze model with a texture of
 * grass-topped dirt and the vanilla poppy on its head. It behaves like the vanilla blaze (hovers, sinks slowly, rises to its
 * target, same values) but attacks with mud instead of fire: bursts of three {@link MudBall}s that hurt and slow.
 * Made of earth: it does not burn in the air like a blaze, is not immune to fire and does not mind water.
 * Variety without another monster (owner 2026-12-13): every Mud Blaze is drawn with a red poppy or a yellow dandelion
 * on its head, chosen at random when it is created and saved with it (like the mooshroom's and the frog's variants).
 */
public class MudBlaze extends Monster {
    private static final EntityDataAccessor<Boolean> DATA_CHARGED = SynchedEntityData.defineId(MudBlaze.class,
            EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_FLOWER = SynchedEntityData.defineId(MudBlaze.class,
            EntityDataSerializers.INT);

    /** The flower on its head: the vanilla poppy (left of the middle) or the vanilla dandelion (right of it). */
    public enum Flower {
        POPPY("poppy"),
        DANDELION("dandelion");

        private final String serializedName;

        Flower(String serializedName) {
            this.serializedName = serializedName;
        }

        public String serializedName() {
            return serializedName;
        }

        public static Flower byName(String name) {
            for (Flower flower : values()) {
                if (flower.serializedName.equals(name)) {
                    return flower;
                }
            }
            return POPPY;
        }
    }

    private float allowedHeightOffset = 0.5F;
    private int nextHeightOffsetChangeTick;

    public MudBlaze(EntityType<? extends MudBlaze> type, Level level) {
        super(type, level);
        xpReward = 10;
        if (!level.isClientSide()) {
            setFlower(getRandom().nextBoolean() ? Flower.POPPY : Flower.DANDELION);
        }
    }

    /** The vanilla blaze's values. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(4, new MudBlazeAttackGoal(this));
        goalSelector.addGoal(5, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 1.0, 0.0F));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CHARGED, false);
        builder.define(DATA_FLOWER, Flower.POPPY.ordinal());
    }

    public Flower getFlower() {
        int index = entityData.get(DATA_FLOWER);
        return index >= 0 && index < Flower.values().length ? Flower.values()[index] : Flower.POPPY;
    }

    public void setFlower(Flower flower) {
        entityData.set(DATA_FLOWER, flower.ordinal());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("Flower", getFlower().serializedName());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setFlower(Flower.byName(input.getStringOr("Flower", Flower.POPPY.serializedName())));
    }

    public boolean isCharged() {
        return entityData.get(DATA_CHARGED);
    }

    public void setCharged(boolean charged) {
        entityData.set(DATA_CHARGED, charged);
    }

    /** Like the blaze: it sinks slowly instead of falling. Crumbs of earth fall from it, more while it charges. */
    @Override
    public void aiStep() {
        if (!onGround() && getDeltaMovement().y < 0.0) {
            setDeltaMovement(getDeltaMovement().multiply(1.0, 0.6, 1.0));
        }
        if (level().isClientSide()) {
            RandomSource random = getRandom();
            int count = isCharged() ? 3 : (random.nextInt(4) == 0 ? 1 : 0);
            for (int i = 0; i < count; i++) {
                level().addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST,
                        (i % 2 == 0 ? Blocks.MUD : Blocks.DIRT).defaultBlockState()), getRandomX(0.5), getRandomY(),
                        getRandomZ(0.5), 0.0, 0.0, 0.0);
            }
        }
        super.aiStep();
    }

    /** Like the blaze: it rises when its target is higher up. */
    @Override
    protected void customServerAiStep(ServerLevel level) {
        if (--nextHeightOffsetChangeTick <= 0) {
            nextHeightOffsetChangeTick = 100;
            allowedHeightOffset = (float) getRandom().triangle(0.5, 6.891);
        }
        LivingEntity target = getTarget();
        if (target != null && target.getEyeY() > getEyeY() + allowedHeightOffset && canAttack(target)) {
            Vec3 movement = getDeltaMovement();
            setDeltaMovement(movement.add(0.0, (0.3 - movement.y) * 0.3, 0.0));
            needsSync = true;
        }
        super.customServerAiStep(level);
    }

    /** One mud ball from the blaze's middle at the target, aimed with an arc like the snow golem's snowballs. */
    public void throwMudBall(LivingEntity target) {
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        ItemStack stack = new ItemStack(MudBlazes.mudBall);
        MudBall ball = new MudBall(server, this, stack);
        ball.setPos(getX(), getY(0.5) + 0.5, getZ());
        double dx = target.getX() - ball.getX();
        double dy = target.getEyeY() - 1.1 - ball.getY();
        double dz = target.getZ() - ball.getZ();
        double arc = Math.sqrt(dx * dx + dz * dz) * 0.2;
        ball.shoot(dx, dy + arc, dz, 1.4F, 6.0F);
        server.addFreshEntity(ball);
        playSound(SoundEvents.SNOWBALL_THROW, 1.0F, 0.5F + getRandom().nextFloat() * 0.2F);
        playSound(SoundEvents.MUD_PLACE, 1.0F, 0.8F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BLAZE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.MUD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BLAZE_DEATH;
    }

    /** Blaze voice, deeper: a blaze of earth. */
    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7F;
    }
}
