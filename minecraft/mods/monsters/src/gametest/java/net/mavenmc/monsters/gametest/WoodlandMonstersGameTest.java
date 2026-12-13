package net.mavenmc.monsters.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.monsters.carnivorousplant.CarnivorousPlant;
import net.mavenmc.monsters.carnivorousplant.CarnivorousPlants;
import net.mavenmc.monsters.dryad.Dryad;
import net.mavenmc.monsters.dryad.Dryads;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.phys.Vec3;

/** Server game tests for the Dryad and the Carnivorous Plant (owner concept sheets 2026-12-13). */
public final class WoodlandMonstersGameTest {

    private static LivingEntity husk(GameTestHelper helper, float x, float z) {
        return mob(helper, "husk", x, z);
    }

    @SuppressWarnings("unchecked")
    private static LivingEntity mob(GameTestHelper helper, String name, float x, float z) {
        var type = (EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(name));
        return helper.spawnWithNoFreeWill(type, x, 1, z);
    }

    // ------------------------------------------------------------------ Dryad

    /** Owner 2026-12-13: there are archers with a bow and swordswomen with a wooden sword; never armour. */
    @GameTest
    public void dryadSpawnsAsArcherOrSwordswoman(GameTestHelper helper) {
        int archers = 0;
        int swords = 0;
        for (int i = 0; i < 20; i++) {
            Dryad dryad = helper.spawnWithNoFreeWill(Dryads.DRYAD, 1.5F + i % 5, 1.0F, 1.5F + i / 5);
            dryad.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(dryad.blockPosition()),
                    EntitySpawnReason.SPAWN_ITEM_USE, null);
            ItemStack held = dryad.getMainHandItem();
            helper.assertTrue(held.is(Items.BOW) || held.is(Items.WOODEN_SWORD), "it holds " + held);
            helper.assertTrue(dryad.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                    && dryad.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "it wears armour");
            helper.assertTrue(!dryad.canPickUpLoot(), "it picks up items");
            if (held.is(Items.BOW)) {
                archers++;
            } else {
                swords++;
            }
        }
        helper.assertTrue(archers > 0 && swords > 0, "only one kind: " + archers + " archers, " + swords + " swords");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(Dryads.spawnEgg), Dryads.DRYAD), "spawn egg");
        helper.assertTrue(helper.spawn(Dryads.DRYAD, 2.5F, 1.0F, 2.5F).getAttributeValue(Attributes.MAX_HEALTH) == 22.0,
                "max health");
        helper.succeed();
    }

    /** The archer acts like a skeleton: it shoots arrows at its target. */
    @GameTest(maxTicks = 200)
    public void dryadArcherShootsLikeASkeleton(GameTestHelper helper) {
        Dryad dryad = helper.spawn(Dryads.DRYAD, 1.5F, 1.0F, 1.5F);
        dryad.setArcher(true);
        LivingEntity husk = husk(helper, 6.5F, 6.5F);
        dryad.setTarget(husk);
        helper.succeedWhen(() -> helper.assertTrue(!helper.getLevel().getEntitiesOfClass(AbstractArrow.class,
                dryad.getBoundingBox().inflate(12.0)).isEmpty(), "the archer has not shot"));
    }

    /** The swordswoman acts like a wither skeleton: she runs at her target and strikes with the sword. */
    @GameTest(maxTicks = 200)
    public void dryadSwordswomanStrikesInMelee(GameTestHelper helper) {
        Dryad dryad = helper.spawn(Dryads.DRYAD, 1.5F, 1.0F, 1.5F);
        dryad.setArcher(false);
        LivingEntity husk = husk(helper, 5.5F, 5.5F);
        float before = husk.getHealth();
        dryad.setTarget(husk);
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < before, "the swordswoman has not struck");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(AbstractArrow.class,
                    dryad.getBoundingBox().inflate(12.0)).isEmpty(), "the swordswoman shot an arrow");
        });
    }

    // ------------------------------------------------------------------ Carnivorous Plant

    @GameTest
    public void carnivorousPlantIsHostileAndPoisonProof(GameTestHelper helper) {
        CarnivorousPlant plant = helper.spawn(CarnivorousPlants.CARNIVOROUS_PLANT, 2.5F, 1.0F, 2.5F);
        helper.assertTrue(plant.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0.0, "it can walk");
        helper.assertTrue(!plant.addEffect(new MobEffectInstance(MobEffects.POISON, 100)), "poison harms it");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(CarnivorousPlants.spawnEgg),
                CarnivorousPlants.CARNIVOROUS_PLANT), "spawn egg");
        helper.succeed();
    }

    /** Owner 2026-12-13: it is stationary - pushes and knocks do not move it. */
    @GameTest(maxTicks = 60)
    public void carnivorousPlantStaysRooted(GameTestHelper helper) {
        CarnivorousPlant plant = helper.spawn(CarnivorousPlants.CARNIVOROUS_PLANT, 2.5F, 1.0F, 2.5F);
        Vec3 start = plant.position();
        plant.setDeltaMovement(1.0, 0.0, 1.0);
        plant.push(1.0, 0.0, 0.5);
        LivingEntity husk = husk(helper, 2.5F, 3.0F);
        plant.push(husk);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(plant.position().subtract(start).horizontalDistance() < 0.01, "it moved from its spot");
            helper.succeed();
        });
    }

    /** It snaps at prey within reach: the bite hurts and poisons like the cave spider's (prey: a cow - undead such
     * as husks are immune to poison). */
    @GameTest(maxTicks = 120)
    public void carnivorousPlantSnapsAndPoisons(GameTestHelper helper) {
        CarnivorousPlant plant = helper.spawn(CarnivorousPlants.CARNIVOROUS_PLANT, 2.5F, 1.0F, 2.5F);
        LivingEntity husk = mob(helper, "cow", 2.5F, 5.5F);
        float before = husk.getHealth();
        plant.setTarget(husk);
        boolean poisons = helper.getLevel().getDifficulty() == Difficulty.NORMAL
                || helper.getLevel().getDifficulty() == Difficulty.HARD;
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < before, "it has not bitten its prey 3 blocks away (reach 3.5)");
            helper.assertTrue(!poisons || husk.hasEffect(MobEffects.POISON), "the bite did not poison");
        });
    }

    /** Prey beyond its reach is safe: it stays put and does not bite. */
    @GameTest(maxTicks = 100)
    public void carnivorousPlantCannotReachFarPrey(GameTestHelper helper) {
        CarnivorousPlant plant = helper.spawn(CarnivorousPlants.CARNIVOROUS_PLANT, 1.5F, 1.0F, 1.5F);
        LivingEntity husk = husk(helper, 1.5F, 6.5F);
        float before = husk.getHealth();
        plant.setTarget(husk);
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(husk.getHealth() == before, "it bit prey 5 blocks away");
            helper.succeed();
        });
    }
}
