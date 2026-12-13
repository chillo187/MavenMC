package net.mavenmc.monsters.dryad;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.RestrictSunGoal;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * The Dryad (working name; owner concept sheet "Dryade" 2026-12-13): a human / skeleton figure whose bones are
 * branches, with hair of red petals. Hostile. Owner 2026-12-13: there are two kinds -
 * <ul>
 * <li>the archer with a bow acts like a skeleton (keeps its distance and shoots);</li>
 * <li>the swordswoman with a wooden sword acts like a wither skeleton (runs at you and strikes).</li>
 * </ul>
 * Both behaviours are the vanilla skeleton's: the vanilla base class switches between bow and melee by what the
 * dryad holds. Each one spawns with one of the two at random (half and half). Not undead and not in the vanilla
 * burn-in-daylight tag: it does not burn in the sun. Values (owner: attributes are mine to choose): 22 health,
 * armour 2 (bark), speed 0.25 like a skeleton; the wooden sword hits for 5 (2 + the sword's 3). It never wears armour
 * and picks nothing up, so it always looks like the sheet.
 */
public class Dryad extends AbstractSkeleton {
    public Dryad(EntityType<? extends Dryad> type, Level level) {
        super(type, level);
    }

    /** The skeleton's goals, without its fear of the sun (keeping out of daylight): the dryad does not burn. */
    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal -> goal instanceof RestrictSunGoal || goal instanceof FleeSunGoal);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractSkeleton.createAttributes()
                .add(Attributes.MAX_HEALTH, 22.0)
                .add(Attributes.ARMOR, 2.0);
    }

    /** One of the two kinds at random: the bow (skeleton-like) or the wooden sword (wither-skeleton-like). */
    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        setArcher(random.nextBoolean());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
            EntitySpawnReason reason, SpawnGroupData data) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data);
        setCanPickUpLoot(false);
        return result;
    }

    /** Gives it the bow (true) or the wooden sword (false); the vanilla base class picks the matching attack. */
    public void setArcher(boolean archer) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(archer ? Items.BOW : Items.WOODEN_SWORD));
        reassessWeaponGoal();
    }

    public boolean isArcher() {
        return getMainHandItem().is(Items.BOW);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CHERRY_LEAVES_STEP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOD_BREAK;
    }

    @Override
    protected SoundEvent getStepSound() {
        return SoundEvents.AZALEA_STEP;
    }
}
