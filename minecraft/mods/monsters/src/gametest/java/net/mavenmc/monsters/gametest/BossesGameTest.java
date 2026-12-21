package net.mavenmc.monsters.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.monsters.elderent.ElderEnt;
import net.mavenmc.monsters.elderent.ElderEnts;
import net.mavenmc.monsters.elderent.GraspingRoots;
import net.mavenmc.monsters.nagaqueen.NagaQueen;
import net.mavenmc.monsters.nagaqueen.NagaQueens;
import net.mavenmc.monsters.nagaqueen.NagaSegment;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Server game tests for the bosses Elder Ent and Naga Queen (owner concept sheets 2026-12-13). */
public final class BossesGameTest {

    @SuppressWarnings("unchecked")
    private static LivingEntity mob(GameTestHelper helper, String name, float x, float z) {
        var type = (EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace(name));
        return helper.spawnWithNoFreeWill(type, x, 1, z);
    }

    /** Points the player's eyes at a spot. */
    private static void lookAt(Player player, Vec3 at) {
        Vec3 d = at.subtract(player.getEyePosition());
        float yaw = (float) (Mth.atan2(d.z, d.x) * Mth.RAD_TO_DEG) - 90.0F;
        player.setYRot(yaw);
        player.setYHeadRot(yaw);                     // a living entity looks along its head's turn
        player.setXRot((float) -(Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG));
    }

    // ------------------------------------------------------------------ Elder Ent

    @GameTest
    public void elderEntIsAStationaryBoss(GameTestHelper helper) {
        ElderEnt ent = helper.spawn(ElderEnts.ELDER_ENT, 4.5F, 1.0F, 4.5F);
        helper.assertTrue(ent.getAttributeValue(Attributes.MAX_HEALTH) == 300.0, "max health");
        helper.assertTrue(ent.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0.0, "it can walk");
        helper.assertTrue(!ent.removeWhenFarAway(1000.0), "it despawns");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(ElderEnts.spawnEgg), ElderEnts.ELDER_ENT), "spawn egg");
        helper.succeed();
    }

    /** Owner 2026-12-13: its weak spot is its face - a blow aimed at the face hurts far more than one on the bark. */
    @GameTest
    public void elderEntFaceIsItsWeakSpot(GameTestHelper helper) {
        ElderEnt faced = helper.spawnWithNoFreeWill(ElderEnts.ELDER_ENT, 3.5F, 1.0F, 3.5F);
        ElderEnt barked = helper.spawnWithNoFreeWill(ElderEnts.ELDER_ENT, 3.5F, 1.0F, 3.5F);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (ElderEnt ent : new ElderEnt[] {faced, barked}) {
            ent.setYRot(0.0F);
            ent.setYBodyRot(0.0F);
        }
        Vec3 front = faced.faceCentre().add(faced.forward().scale(2.0));
        player.setPos(front.x, faced.getY() + 2.6, front.z);
        lookAt(player, faced.faceCentre());
        helper.assertTrue(faced.inFace(faced.faceCentre(), 0.0), "the face centre is not on the face");
        float before = faced.getHealth();
        faced.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 10.0F);
        float faceHit = before - faced.getHealth();
        Vec3 side = barked.position().add(0.0, 4.2, 0.0);                 // the middle of the trunk, face height
        Vec3 beside = barked.position().add(new Vec3(3.5, 0.0, 1.0));    // beside the trunk, hitting its flank
        player.setPos(beside.x, barked.getY() + 2.6, beside.z);
        lookAt(player, side);
        before = barked.getHealth();
        barked.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(player), 10.0F);
        float barkHit = before - barked.getHealth();
        helper.assertTrue(faceHit > 0.0F && faceHit > barkHit * 5.0F,
                "face " + faceHit + " is not far more than bark " + barkHit + " (eye " + player.getEyePosition()
                        + ", look " + player.getViewVector(1.0F) + ", face " + faced.faceCentre() + ", ent "
                        + faced.position() + ", yaw " + faced.getYRot() + ")");
        helper.succeed();
    }

    /** Its roots strike whoever stands near it. */
    @GameTest(maxTicks = 120)
    public void elderEntStrikesWithItsRoots(GameTestHelper helper) {
        ElderEnt ent = helper.spawn(ElderEnts.ELDER_ENT, 4.5F, 1.0F, 1.5F);
        ent.setYRot(0.0F);
        ent.setYBodyRot(0.0F);
        LivingEntity cow = mob(helper, "cow", 4.5F, 6.5F);
        float before = cow.getHealth();
        // Mock players of tests running nearby are players within its follow range: keep its target on the cow.
        helper.onEachTick(() -> ent.setTarget(cow));
        helper.succeedWhen(() -> helper.assertTrue(cow.getHealth() < before, "no root struck the cow 5 blocks away"));
    }

    /**
     * Further away its roots come under the ground, break out at the target's feet and hold it. The hold lasts 3 s
     * (its slowness 5 ticks at a time), so it is noted on the tick it is seen, not checked at the end.
     */
    @GameTest(maxTicks = 240)
    public void elderEntGripsFromUnderground(GameTestHelper helper) {
        ElderEnt ent = helper.spawn(ElderEnts.ELDER_ENT, 1.5F, 1.0F, 1.5F);
        LivingEntity cow = mob(helper, "cow", 1.5F, 11.5F);
        float before = cow.getHealth();
        boolean[] gripped = new boolean[1];
        boolean[] held = new boolean[1];
        helper.onEachTick(() -> {
            // Mock players of tests running nearby are players within its follow range: keep its target on the cow.
            ent.setTarget(cow);
            boolean roots = !helper.getLevel().getEntitiesOfClass(GraspingRoots.class,
                    cow.getBoundingBox().inflate(2.0), r -> r.held() == cow).isEmpty();
            gripped[0] |= roots;
            held[0] |= roots && cow.hasEffect(MobEffects.SLOWNESS);
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(gripped[0], "no roots broke out at the cow");
            helper.assertTrue(held[0], "the roots did not hold the cow");
            helper.assertTrue(cow.getHealth() < before, "the roots did not hurt the cow");
        });
    }

    // ------------------------------------------------------------------ Naga Queen

    /** She is a boss with a body of segments; a hit on a segment hurts her. */
    @GameTest(maxTicks = 60)
    public void nagaQueenHasABodyOfSegments(GameTestHelper helper) {
        NagaQueen naga = helper.spawnWithNoFreeWill(NagaQueens.NAGA_QUEEN, 4.5F, 1.0F, 4.5F);
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(NagaQueens.spawnEgg), NagaQueens.NAGA_QUEEN), "egg");
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(naga.segments().size() == NagaQueen.MAX_SEGMENTS,
                    "segments: " + naga.segments().size());
            NagaSegment segment = naga.segments().get(2);
            float before = naga.getHealth();
            segment.hurtServer(helper.getLevel(), helper.getLevel().damageSources().magic(), 10.0F);
            helper.assertTrue(naga.getHealth() < before, "a hit on her body did not hurt her");
            helper.succeed();
        });
    }

    /** As the Twilight Forest Naga, she gets shorter as she loses health; her body goes with her. */
    @GameTest(maxTicks = 60)
    public void nagaQueenGetsShorter(GameTestHelper helper) {
        NagaQueen naga = helper.spawnWithNoFreeWill(NagaQueens.NAGA_QUEEN, 4.5F, 1.0F, 4.5F);
        naga.setHealth(naga.getMaxHealth() * 0.3F);
        java.util.List<NagaSegment> body = new java.util.ArrayList<>();
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(naga.segments().size() == 4, "segments at 30 % health: " + naga.segments().size());
            body.addAll(naga.segments());
            naga.discard();
        });
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(body.stream().allMatch(NagaSegment::isRemoved), "her body stayed behind");
            helper.succeed();
        });
    }

    /** She attacks: circling, charging and biting hurt her target. */
    @GameTest(maxTicks = 300)
    public void nagaQueenAttacks(GameTestHelper helper) {
        NagaQueen naga = helper.spawn(NagaQueens.NAGA_QUEEN, 2.5F, 1.0F, 2.5F);
        LivingEntity cow = mob(helper, "cow", 7.5F, 7.5F);
        float before = cow.getHealth();
        naga.setTarget(cow);
        helper.succeedWhen(() -> helper.assertTrue(cow.getHealth() < before, "the cow was not hurt"));
    }
}
