package net.mavenmc.monsters.nagaqueen;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;

/**
 * One segment of the Naga Queen's body. She lays her segments along the path her head took; a hit on a segment
 * hurts her. Segments are not saved: she builds her body again when she is loaded.
 */
public class NagaSegment extends Mob {
    private static final EntityDataAccessor<Float> DATA_SCALE = SynchedEntityData.defineId(NagaSegment.class,
            EntityDataSerializers.FLOAT);

    private NagaQueen owner;
    private int orphanTicks;

    public NagaSegment(EntityType<? extends NagaSegment> type, Level level) {
        super(type, level);
        setNoGravity(true);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SCALE, 1.0F);
    }

    void setOwner(NagaQueen owner) {
        this.owner = owner;
    }

    public NagaQueen owner() {
        return owner;
    }

    /** Size of this segment (smaller towards the tail). */
    public float segmentScale() {
        return entityData.get(DATA_SCALE);
    }

    void setSegmentScale(float scale) {
        if (scale != segmentScale()) {
            entityData.set(DATA_SCALE, scale);
        }
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(0.0, 0.0, 0.0);
        if (!level().isClientSide() && (owner == null || owner.isRemoved()) && ++orphanTicks > 5) {
            discard();
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (owner != null && owner.isAlive() && source.getEntity() != owner) {
            owner.hurtServer(level, source, amount);
        }
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
