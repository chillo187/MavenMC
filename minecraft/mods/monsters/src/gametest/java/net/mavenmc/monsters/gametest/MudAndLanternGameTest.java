package net.mavenmc.monsters.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.monsters.lanternslime.LanternLightBlock;
import net.mavenmc.monsters.lanternslime.LanternSlime;
import net.mavenmc.monsters.lanternslime.LanternSlimes;
import net.mavenmc.monsters.mudblaze.MudBall;
import net.mavenmc.monsters.mudblaze.MudBlaze;
import net.mavenmc.monsters.mudblaze.MudBlazes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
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
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;

/** Server game tests for the Mud Blaze and the Lantern Slime (owner reference pictures 2026-12-13). */
public final class MudAndLanternGameTest {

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

    /** [hunts players on sight, fights back] read from the target goals (mock players count as creative). */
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

    @GameTest
    public void mudBlazeHasTheBlazesValuesAndIsHostile(GameTestHelper helper) {
        MudBlaze blaze = spawn(helper, MudBlazes.MUD_BLAZE, 2.5F, 1.0F, 2.5F);
        helper.assertTrue(blaze.getAttributeValue(Attributes.MAX_HEALTH) == 20.0, "max health");
        helper.assertTrue(blaze.getAttributeValue(Attributes.ATTACK_DAMAGE) == 6.0, "attack damage");
        helper.assertTrue(blaze.getAttributeValue(Attributes.FOLLOW_RANGE) == 48.0, "follow range");
        helper.assertTrue(!blaze.fireImmune(), "a blaze of earth must not be immune to fire");
        helper.assertTrue(blaze.getBbWidth() == 0.6F && blaze.getBbHeight() == 1.8F, "hitbox");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(MudBlazes.spawnEgg), MudBlazes.MUD_BLAZE), "spawn egg");
        boolean[] found = targets(blaze);
        helper.assertTrue(found[0] && found[1], "the Mud Blaze is not hostile");
        helper.succeed();
    }

    /** Variety (owner 2026-12-13): Mud Blazes come with a poppy or a dandelion, chosen at random. */
    @GameTest
    public void mudBlazesWearPoppiesAndDandelions(GameTestHelper helper) {
        boolean poppy = false;
        boolean dandelion = false;
        for (int i = 0; i < 64; i++) {
            MudBlaze blaze = MudBlazes.MUD_BLAZE.create(helper.getLevel(), EntitySpawnReason.COMMAND);
            helper.assertTrue(blaze != null, "Mud Blaze could not be created");
            poppy |= blaze.getFlower() == MudBlaze.Flower.POPPY;
            dandelion |= blaze.getFlower() == MudBlaze.Flower.DANDELION;
        }
        helper.assertTrue(poppy && dandelion, "the flowers are not mixed: poppy " + poppy + ", dandelion " + dandelion);
        helper.assertTrue(MudBlaze.Flower.byName("dandelion") == MudBlaze.Flower.DANDELION
                && MudBlaze.Flower.byName("unknown") == MudBlaze.Flower.POPPY, "saved flower names");
        helper.succeed();
    }

    @GameTest
    public void mudBlazeThrowsMudBalls(GameTestHelper helper) {
        MudBlaze blaze = spawn(helper, MudBlazes.MUD_BLAZE, 2.5F, 1.0F, 1.5F);
        LivingEntity husk = husk(helper, 2.5F, 6.5F);
        blaze.throwMudBall(husk);
        helper.assertTrue(!helper.getLevel().getEntitiesOfClass(MudBall.class, blaze.getBoundingBox().inflate(3.0))
                .isEmpty(), "no mud ball was thrown");
        helper.succeed();
    }

    @GameTest
    public void mudBallHurtsAndSlowsWhatItHits(GameTestHelper helper) {
        MudBlaze blaze = spawn(helper, MudBlazes.MUD_BLAZE, 2.5F, 1.0F, 0.5F);
        LivingEntity husk = husk(helper, 2.5F, 4.5F);
        float before = husk.getHealth();
        MudBall ball = new MudBall(helper.getLevel(), blaze, new ItemStack(MudBlazes.mudBall));
        BlockPos start = helper.absolutePos(new BlockPos(2, 2, 1));
        ball.setPos(start.getX() + 0.5, start.getY() + 0.2, start.getZ() + 0.5);
        ball.shoot(0.0, 0.0, 1.0, 1.2F, 0.0F);
        helper.getLevel().addFreshEntity(ball);
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < before, "the mud ball has not hit");
            helper.assertTrue(husk.hasEffect(MobEffects.SLOWNESS), "the mud ball did not slow its target");
        });
    }

    @GameTest
    public void lanternSlimeIsNeutral(GameTestHelper helper) {
        LanternSlime slime = spawn(helper, LanternSlimes.LANTERN_SLIME, 2.5F, 2.0F, 2.5F);
        boolean[] found = targets(slime);
        helper.assertTrue(!found[0], "the Lantern Slime hunts players - it must be neutral");
        helper.assertTrue(found[1], "the Lantern Slime does not defend itself");
        helper.assertTrue(slime.getAttributeValue(Attributes.MAX_HEALTH) == 8.0, "max health");
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(LanternSlimes.spawnEgg), LanternSlimes.LANTERN_SLIME),
                "spawn egg");
        helper.succeed();
    }

    /** It lights its block, moves the light with it and takes it away when it is gone. */
    @GameTest(maxTicks = 100)
    public void lanternSlimeGivesLightThatMovesWithIt(GameTestHelper helper) {
        LanternSlime slime = spawn(helper, LanternSlimes.LANTERN_SLIME, 1.5F, 2.0F, 2.5F);
        helper.runAfterDelay(10, () -> {
            BlockPos first = slime.lightPos();
            helper.assertTrue(first != null && helper.getLevel().getBlockState(first).is(LanternSlimes.lanternLight),
                    "no light where the slime floats");
            helper.assertTrue(helper.getLevel().getBrightness(LightLayer.BLOCK, first) >= LanternLightBlock.LIGHT_LEVEL,
                    "the light block does not give light");
            slime.setPos(slime.getX() + 3.0, slime.getY(), slime.getZ());
            helper.runAfterDelay(10, () -> {
                BlockPos second = slime.lightPos();
                helper.assertTrue(helper.getLevel().getBlockState(first).isAir(), "the old light stayed behind");
                helper.assertTrue(second != null && !second.equals(first)
                        && helper.getLevel().getBlockState(second).is(LanternSlimes.lanternLight), "the light did not move");
                slime.discard();
                helper.assertTrue(helper.getLevel().getBlockState(second).isAir(), "the light stayed after the slime");
                helper.succeed();
            });
        });
    }

    /** A light block that no slime claims (for example after a crash) removes itself. */
    @GameTest(maxTicks = 100)
    public void lanternLightWithoutSlimeRemovesItself(GameTestHelper helper) {
        BlockPos pos = new BlockPos(4, 2, 4);
        helper.setBlock(pos, LanternSlimes.lanternLight.defaultBlockState());
        helper.assertTrue(helper.getBlockState(pos).is(LanternSlimes.lanternLight), "light block not placed");
        helper.runAfterDelay(LanternLightBlock.CHECK_TICKS + 5, () -> {
            helper.assertTrue(helper.getBlockState(pos).is(Blocks.AIR), "the orphaned light block stayed");
            helper.succeed();
        });
    }

    /** Five Lantern Slimes close together form one swarm of three and one of two - never more than three. */
    @GameTest(maxTicks = 100)
    public void lanternSlimesFormSwarmsOfAtMostThree(GameTestHelper helper) {
        LanternSlime[] slimes = new LanternSlime[5];
        for (int i = 0; i < slimes.length; i++) {
            slimes[i] = spawn(helper, LanternSlimes.LANTERN_SLIME, 1.5F + i, 2.0F + (i % 2), 3.5F);
        }
        helper.runAfterDelay(50, () -> {
            int inSwarms = 0;
            for (LanternSlime slime : slimes) {
                helper.assertTrue(slime.swarmSize() <= 3, "a swarm grew to " + slime.swarmSize());
                helper.assertTrue(slime.followerCount() <= LanternSlime.MAX_FOLLOWERS, "too many followers");
                if (slime.swarmSize() >= 2) {
                    inSwarms++;
                }
            }
            helper.assertTrue(inSwarms == 5, "only " + inSwarms + " of 5 slimes found a swarm");
            helper.succeed();
        });
    }
}
