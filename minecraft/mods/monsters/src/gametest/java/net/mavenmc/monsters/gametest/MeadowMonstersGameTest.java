package net.mavenmc.monsters.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.monsters.blossommoth.BlossomMoth;
import net.mavenmc.monsters.blossommoth.BlossomMoths;
import net.mavenmc.monsters.foreststag.ForestStag;
import net.mavenmc.monsters.foreststag.ForestStags;
import net.mavenmc.monsters.rootbiter.RootBiter;
import net.mavenmc.monsters.rootbiter.RootBiters;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.block.Blocks;

/** Server game tests for the Forest Stag, the Root Biter and the Blossom Moth (owner concept sheets 2026-12-13). */
public final class MeadowMonstersGameTest {

    @SuppressWarnings("unchecked")
    private static LivingEntity husk(GameTestHelper helper, float x, float z) {
        var type = (EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        return helper.spawnWithNoFreeWill(type, x, 1, z);
    }

    private static <T extends Mob> T spawn(GameTestHelper helper, EntityType<T> type, float x, float y, float z) {
        T mob = helper.spawnWithNoFreeWill(type, x, y, z);
        mob.setYRot(0.0F);
        mob.setYHeadRot(0.0F);
        mob.setYBodyRot(0.0F);
        return mob;
    }

    /** [hunts players on sight, fights back] read from the target goals. */
    private static boolean[] targets(Mob mob) {
        boolean[] found = new boolean[2];
        try {
            java.lang.reflect.Field field = Mob.class.getDeclaredField("targetSelector");
            field.setAccessible(true);
            GoalSelector selector = (GoalSelector) field.get(mob);
            java.lang.reflect.Field type = NearestAttackableTargetGoal.class.getDeclaredField("targetType");
            type.setAccessible(true);
            for (WrappedGoal wrapped : selector.getAvailableGoals()) {
                if (wrapped.getGoal() instanceof NearestAttackableTargetGoal<?> goal && type.get(goal) == Player.class) {
                    found[0] = true;
                }
                found[1] |= wrapped.getGoal() instanceof HurtByTargetGoal;
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("target goals not readable: " + e);
        }
        return found;
    }

    // ------------------------------------------------------------------ Forest Stag

    @GameTest
    public void forestStagIsNeutral(GameTestHelper helper) {
        ForestStag stag = spawn(helper, ForestStags.FOREST_STAG, 2.5F, 1.0F, 2.5F);
        boolean[] found = targets(stag);
        helper.assertTrue(!found[0], "the Forest Stag hunts players - it must be neutral");
        helper.assertTrue(found[1], "the Forest Stag does not fight back when provoked");
        helper.assertTrue(stag.getAttributeValue(Attributes.MAX_HEALTH) == 24.0, "max health");
        helper.assertTrue(stag.getAttributeValue(Attributes.ATTACK_DAMAGE) == 6.0, "ram damage");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(ForestStags.spawnEgg), ForestStags.FOREST_STAG),
                "spawn egg");
        helper.succeed();
    }

    /** The stomp hurts and throws back what stands close - but not the other stags of its group. */
    @GameTest
    public void forestStagStompKnocksBackEnemiesButNotStags(GameTestHelper helper) {
        ForestStag stag = spawn(helper, ForestStags.FOREST_STAG, 2.5F, 1.0F, 2.5F);
        ForestStag mate = spawn(helper, ForestStags.FOREST_STAG, 0.5F, 1.0F, 2.5F);
        LivingEntity husk = husk(helper, 4.5F, 2.5F);
        float before = husk.getHealth();
        float mateBefore = mate.getHealth();
        stag.stomp(helper.getLevel());
        helper.assertTrue(husk.getHealth() < before, "the stomp did not hurt the enemy");
        helper.assertTrue(husk.getDeltaMovement().x > 0.1, "the stomp did not throw the enemy away from the stag: "
                + husk.getDeltaMovement());
        helper.assertTrue(mate.getHealth() == mateBefore, "the stomp hurt another stag");
        helper.succeed();
    }

    // ------------------------------------------------------------------ Root Biter

    @GameTest
    public void rootBiterIsHostile(GameTestHelper helper) {
        RootBiter biter = spawn(helper, RootBiters.ROOT_BITER, 2.5F, 1.0F, 2.5F);
        boolean[] found = targets(biter);
        helper.assertTrue(found[0] && found[1], "the Root Biter is not hostile");
        helper.assertTrue(biter.getAttributeValue(Attributes.MAX_HEALTH) == 12.0, "max health");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(RootBiters.spawnEgg), RootBiters.ROOT_BITER),
                "spawn egg");
        helper.succeed();
    }

    /** It digs in and only its tuft sticks out (smaller hitbox); a hit makes it come up again. */
    @GameTest(maxTicks = 100)
    public void rootBiterBuriesItselfAndComesUpWhenHit(GameTestHelper helper) {
        RootBiter biter = spawn(helper, RootBiters.ROOT_BITER, 2.5F, 1.0F, 2.5F);
        float fullHeight = biter.getBbHeight();
        biter.dig(false);
        helper.runAfterDelay(RootBiter.DIG_TICKS + 5, () -> {
            helper.assertTrue(biter.phase() == RootBiter.Phase.BURIED, "not buried: " + biter.phase());
            helper.assertTrue(biter.getBbHeight() < fullHeight, "buried, the hitbox did not shrink to the tuft");
            biter.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 1.0F);
            helper.assertTrue(biter.phase() == RootBiter.Phase.RISING, "a hit did not make it come up");
            helper.runAfterDelay(RootBiter.RISE_TICKS + 3, () -> {
                helper.assertTrue(biter.isUp() && biter.getBbHeight() == fullHeight, "it did not come all the way up");
                helper.succeed();
            });
        });
    }

    /** In a fight it dives under the earth (nothing reaches it there) and comes up close to its target. */
    @GameTest(maxTicks = 160)
    public void rootBiterTunnelsToItsTarget(GameTestHelper helper) {
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) {
                helper.setBlock(x, 0, z, Blocks.DIRT);
            }
        }
        RootBiter biter = spawn(helper, RootBiters.ROOT_BITER, 0.5F, 1.0F, 0.5F);
        LivingEntity husk = husk(helper, 4.5F, 4.5F);
        biter.setTarget(husk);
        double before = biter.distanceTo(husk);
        biter.dig(true);
        helper.runAfterDelay(RootBiter.DIG_TICKS + 5, () -> {
            helper.assertTrue(biter.phase() == RootBiter.Phase.TUNNEL, "not tunnelling: " + biter.phase());
            float health = biter.getHealth();
            biter.hurtServer(helper.getLevel(), helper.getLevel().damageSources().generic(), 4.0F);
            helper.assertTrue(biter.getHealth() == health, "it was hurt under the earth");
        });
        helper.runAfterDelay(RootBiter.DIG_TICKS + RootBiter.TUNNEL_TICKS + 5, () -> {
            helper.assertTrue(biter.phase() == RootBiter.Phase.RISING || biter.isUp(), "it did not come up again");
            double after = biter.distanceTo(husk);
            helper.assertTrue(after < before && after <= 5.0, "it did not come up close to its target: " + before
                    + " -> " + after);
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ Blossom Moth

    @GameTest
    public void blossomMothIsNeutral(GameTestHelper helper) {
        BlossomMoth moth = spawn(helper, BlossomMoths.BLOSSOM_MOTH, 2.5F, 2.0F, 2.5F);
        boolean[] found = targets(moth);
        helper.assertTrue(!found[0], "the Blossom Moth hunts players - it must be peaceful until threatened");
        helper.assertTrue(found[1], "the Blossom Moth does not defend itself");
        helper.assertTrue(moth.getAttributeValue(Attributes.MAX_HEALTH) == 8.0, "max health");
        helper.assertTrue(moth.isNoGravity(), "the Blossom Moth does not fly");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(BlossomMoths.spawnEgg), BlossomMoths.BLOSSOM_MOTH),
                "spawn egg");
        helper.succeed();
    }

    /** The pollen cloud blinds what is close, briefly, but not the other moths. */
    @GameTest
    public void blossomMothPollenBlindsBriefly(GameTestHelper helper) {
        BlossomMoth moth = spawn(helper, BlossomMoths.BLOSSOM_MOTH, 2.5F, 2.0F, 2.5F);
        BlossomMoth other = spawn(helper, BlossomMoths.BLOSSOM_MOTH, 3.5F, 2.0F, 2.5F);
        LivingEntity near = husk(helper, 2.5F, 4.5F);
        LivingEntity far = husk(helper, 2.5F, 8.5F);
        moth.releasePollen(helper.getLevel());
        helper.assertTrue(near.hasEffect(MobEffects.BLINDNESS), "the pollen did not blind what was close");
        helper.assertTrue(near.getEffect(MobEffects.BLINDNESS).getDuration() <= BlossomMoth.BLINDNESS_TICKS,
                "the blindness is not brief");
        helper.assertTrue(!far.hasEffect(MobEffects.BLINDNESS), "the pollen reached too far");
        helper.assertTrue(!other.hasEffect(MobEffects.BLINDNESS), "the pollen blinded another moth");
        helper.succeed();
    }
}
