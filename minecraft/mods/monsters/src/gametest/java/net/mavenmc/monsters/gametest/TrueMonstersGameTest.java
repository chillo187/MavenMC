package net.mavenmc.monsters.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.mavenmc.monsters.magmamonitor.MagmaMonitor;
import net.mavenmc.monsters.magmamonitor.MagmaMonitors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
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

/** Server game tests for True Monsters: the Magma Monitor's values, bite, fire breath and spawn egg. */
public final class TrueMonstersGameTest {

    /** A husk: does not burn in daylight, so fire on it comes only from the breath. 26.3 has no EntityType constants. */
    @SuppressWarnings("unchecked")
    private static LivingEntity husk(GameTestHelper helper, float x, float z) {
        var type = (EntityType<Mob>) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("husk"));
        return helper.spawnWithNoFreeWill(type, x, 1, z);
    }

    /** A Magma Monitor without AI at (2.5, 1, 2.5) looking south (+z). */
    private static MagmaMonitor monitor(GameTestHelper helper) {
        MagmaMonitor monitor = helper.spawnWithNoFreeWill(MagmaMonitors.MAGMA_MONITOR, 2.5F, 1, 2.5F);
        monitor.setYRot(0.0F);
        monitor.setYHeadRot(0.0F);
        monitor.setYBodyRot(0.0F);
        monitor.setXRot(0.0F);
        return monitor;
    }

    @GameTest
    public void magmaMonitorHasTheRecommendedValues(GameTestHelper helper) {
        MagmaMonitor monitor = monitor(helper);
        helper.assertTrue(monitor.getAttributeValue(Attributes.MAX_HEALTH) == 40.0, "max health");
        helper.assertTrue(monitor.getAttributeValue(Attributes.ATTACK_DAMAGE) == 7.0, "attack damage");
        helper.assertTrue(monitor.getAttributeValue(Attributes.ARMOR) == 6.0, "armour");
        helper.assertTrue(monitor.fireImmune(), "not fire immune");
        helper.assertTrue(monitor.getBbWidth() == 1.5F && monitor.getBbHeight() == 1.3F, "hitbox "
                + monitor.getBbWidth() + " x " + monitor.getBbHeight());
        helper.assertTrue(SpawnEggItem.spawnsEntity(new ItemStack(MagmaMonitors.spawnEgg), MagmaMonitors.MAGMA_MONITOR),
                "spawn egg does not spawn the Magma Monitor");
        helper.succeed();
    }

    /**
     * Owner decision 2026-12-13: always aggressive. Game-test mock players always count as creative (no mob targets
     * them), so the test checks the target goals themselves: players on sight, and whoever hurts it.
     */
    @GameTest
    public void magmaMonitorHuntsPlayersOnSight(GameTestHelper helper) {
        MagmaMonitor monitor = monitor(helper);
        boolean huntsPlayers = false;
        boolean fightsBack = false;
        try {
            java.lang.reflect.Field field = Mob.class.getDeclaredField("targetSelector");
            field.setAccessible(true);
            GoalSelector targets = (GoalSelector) field.get(monitor);
            java.lang.reflect.Field type = NearestAttackableTargetGoal.class.getDeclaredField("targetType");
            type.setAccessible(true);
            for (WrappedGoal wrapped : targets.getAvailableGoals()) {
                if (wrapped.getGoal() instanceof NearestAttackableTargetGoal<?> goal && type.get(goal) == Player.class) {
                    huntsPlayers = true;
                }
                fightsBack |= wrapped.getGoal() instanceof HurtByTargetGoal;
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("target goals not readable: " + e);
        }
        helper.assertTrue(huntsPlayers, "the Magma Monitor does not hunt players");
        helper.assertTrue(fightsBack, "the Magma Monitor does not fight back");
        helper.succeed();
    }

    @GameTest
    public void biteDamagesTheTarget(GameTestHelper helper) {
        MagmaMonitor monitor = monitor(helper);
        LivingEntity husk = husk(helper, 2.5F, 4.5F);
        float before = husk.getHealth();
        boolean hit = monitor.doHurtTarget(helper.getLevel(), husk);
        helper.assertTrue(hit, "bite did not hit");
        helper.assertTrue(husk.getHealth() < before, "bite did no damage");
        helper.succeed();
    }

    @GameTest
    public void fireBreathBurnsTargetsInFrontButNotBehindAndPlacesNoFire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        MagmaMonitor monitor = monitor(helper);
        LivingEntity front = husk(helper, 2.5F, 5.5F);
        LivingEntity behind = husk(helper, 2.5F, 0.8F);
        float frontHealth = front.getHealth();
        float behindHealth = behind.getHealth();

        monitor.applyBreathDamage(level);

        helper.assertTrue(front.getHealth() < frontHealth, "target in front took no damage");
        helper.assertTrue(front.isOnFire(), "target in front does not burn");
        helper.assertTrue(behind.getHealth() == behindHealth && !behind.isOnFire(), "target behind was hit");
        DamageSource source = front.getLastDamageSource();
        helper.assertTrue(source != null && source.is(DamageTypeTags.IS_FIRE), "breath damage is not fire damage");
        helper.assertTrue(source.typeHolder().is(MagmaMonitors.FIRE_BREATH), "wrong damage type");
        for (BlockPos pos : BlockPos.betweenClosed(helper.absolutePos(new BlockPos(0, 0, 0)),
                helper.absolutePos(new BlockPos(5, 4, 7)))) {
            helper.assertTrue(!level.getBlockState(pos).is(Blocks.FIRE), "the breath placed fire at " + pos);
        }
        helper.succeed();
    }

    @GameTest
    public void fireBreathStartsAndEndsWithCooldown(GameTestHelper helper) {
        MagmaMonitor monitor = monitor(helper);
        helper.assertTrue(monitor.canBreatheFire(), "cannot breathe at the start");
        monitor.startFireBreath();
        helper.assertTrue(monitor.isBreathingFire() && !monitor.canBreatheFire(), "breath did not start");
        monitor.stopFireBreath();
        helper.assertTrue(!monitor.isBreathingFire() && !monitor.canBreatheFire(), "no cooldown after the breath");
        helper.succeed();
    }
}
